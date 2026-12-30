package com.iot.common.migration;

import com.iot.common.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 迁移执行器：负责在一个库上把脚本集合执行到位。
 *
 * <p>主库与组织库共用本类，差异只体现在 scope 与脚本目录上。执行规则：</p>
 * <ul>
 *   <li>已成功登记的版本跳过，已失败的版本重跑；</li>
 *   <li>每条语句先做风险判定：禁止项直接中止，破坏性语句先归档再执行；</li>
 *   <li>失败写入版本表（含语句序号与摘要），failFast 时抛出中断启动。</li>
 * </ul>
 */
@Component
public class SchemaMigrator
{
    private static final Logger log = LoggerFactory.getLogger(SchemaMigrator.class);

    private static final int PREVIEW_LENGTH = 180;

    private final SchemaVersionRepository versionRepository = new SchemaVersionRepository();

    private final SqlStatementGuard guard = new SqlStatementGuard();

    /**
     * 执行一批脚本。
     *
     * @param connection     目标库连接（已指向要迁移的库）
     * @param scope          master / tenant
     * @param scripts        按版本升序的脚本
     * @param options        执行选项
     * @param baselineVersion 版本表为空时写入的基线版本，可为空
     * @return 执行结果
     */
    public MigrationResult migrate(Connection connection, String scope, List<SqlScript> scripts,
            MigrationOptions options, String baselineVersion)
    {
        if (options.isDryRun())
        {
            return dryRun(connection, scope, scripts);
        }
        MigrationResult result = new MigrationResult(scope);
        versionRepository.ensureTable(connection);
        Map<String, SchemaVersionRecord> existing = versionRepository.load(connection, scope);
        if (existing.isEmpty() && baselineVersion != null && !baselineVersion.trim().isEmpty())
        {
            writeBaseline(connection, scope, baselineVersion.trim());
            existing = versionRepository.load(connection, scope);
        }
        if (scripts.isEmpty())
        {
            log.info("[schema-migration] {} 目录下没有脚本，仅维护版本表", scope);
            return result;
        }
        for (SqlScript script : scripts)
        {
            SchemaVersionRecord record = existing.get(script.getVersion());
            if (record != null && record.isSuccess())
            {
                handleChecksumMismatch(connection, scope, record, script, options);
                result.increaseSkipped();
                continue;
            }
            if (record != null)
            {
                log.warn("[schema-migration] 版本 {} 上次执行失败（{}），本次重试",
                        script.getVersion(), record.getErrorMsg());
            }
            if (blocked(script, result))
            {
                continue;
            }
            executeScript(connection, scope, script, options, result);
        }
        log.info("[schema-migration] {}", result.describe());
        return result;
    }

    /**
     * 已执行脚本的内容被改动时按配置策略处理，避免每次都要人工登录数据库修版本表。
     *
     * <p>repair（默认）：把版本表里的校验值对齐到当前脚本，只告警、不中止、不重跑；
     * fail：strict=true 时中止启动；ignore：仅告警。三种策略都不会重跑脚本本身。</p>
     */
    private void handleChecksumMismatch(Connection connection, String scope, SchemaVersionRecord record,
            SqlScript script, MigrationOptions options)
    {
        if (equals(record.getChecksum(), script.getChecksum()))
        {
            return;
        }
        String message = "迁移脚本内容已变更但版本号未变：" + script.getFileName()
                + "（版本表 " + record.getChecksum() + "，脚本 " + script.getChecksum() + "）";
        if (options.isRepairChecksumOnMismatch())
        {
            versionRepository.updateChecksum(connection, scope, script.getVersion(), script.getChecksum());
            log.warn("[schema-migration] {}；已按 repair 策略自动对齐版本表校验值，脚本不会再执行。"
                    + "若这次改动需要真正生效，请新增版本号脚本", message);
            return;
        }
        if (options.isFailOnChecksumMismatch() && options.isStrict())
        {
            throw new ServiceException(message + "，请改版本号新增脚本，不要修改已执行过的脚本");
        }
        log.warn("[schema-migration] {}", message);
    }

    /**
     * 脚本含禁止自动执行的语句时整脚本跳过：一条都不执行，也不写版本记录。
     *
     * <p>这类语句（清空数据、改权限）属于"人工窗口操作"，让它们把服务启动卡住没有意义；
     * 每次启动都会打印错误日志提醒处理，人工执行或删除脚本后日志即消失。</p>
     */
    private boolean blocked(SqlScript script, MigrationResult result)
    {
        for (String statement : script.getStatements())
        {
            if (guard.classify(statement) == SqlStatementGuard.Risk.FORBIDDEN)
            {
                log.error("[schema-migration] 脚本 {} 含禁止自动执行的语句，整个脚本已跳过（需人工处理）：{}",
                        script.getFileName(), preview(statement));
                result.addBlocked(script.getVersion());
                return true;
            }
        }
        return false;
    }

    private void executeScript(Connection connection, String scope, SqlScript script, MigrationOptions options,
            MigrationResult result)
    {
        long start = System.currentTimeMillis();
        int index = 0;
        String current = null;
        try
        {
            for (String statement : script.getStatements())
            {
                index++;
                current = statement;
                SqlStatementGuard.Risk risk = guard.classify(statement);
                if (risk == SqlStatementGuard.Risk.FORBIDDEN)
                {
                    throw new ServiceException("语句属于禁止自动执行的类型（清空数据或修改账号权限），"
                            + "请人工确认后执行：" + preview(statement));
                }
                if (risk == SqlStatementGuard.Risk.ARCHIVE)
                {
                    if (!script.isArchiveDeclared())
                    {
                        throw new ServiceException("语句会删除数据（删列/删表/改列），"
                                + "需在脚本首行声明 -- @archive 后才会先归档再执行：" + preview(statement));
                    }
                    if (archiveBefore(connection, script, statement, options))
                    {
                        // 删表已用重命名实现，原语句不再执行
                        continue;
                    }
                }
                execute(connection, statement);
            }
            SchemaVersionRecord record = buildRecord(scope, script, true, null,
                    System.currentTimeMillis() - start);
            versionRepository.save(connection, record);
            result.addExecuted(script.getVersion());
            log.info("[schema-migration] {} {} 执行完成：{} 条语句，{} ms",
                    scope, script.getFileName(), index, System.currentTimeMillis() - start);
        }
        catch (Exception e)
        {
            long duration = System.currentTimeMillis() - start;
            String error = "第 " + index + " 条语句：" + preview(current) + " -> " + rootMessage(e);
            versionRepository.save(connection, buildRecord(scope, script, false, error, duration));
            result.markFailed(script.getVersion(), error);
            log.error("[schema-migration] {} {} 执行失败：{}", scope, script.getFileName(), error, e);
            if (options.isFailFast())
            {
                throw new ServiceException("数据库迁移失败[" + scope + "/" + script.getVersion()
                        + "]：" + error);
            }
        }
    }

    /**
     * 破坏性语句执行前的归档动作，归档失败则整条语句中止，绝不裸删。
     *
     * @return true 表示归档动作已替代原语句（删表用重命名），调用方不再执行原语句
     */
    private boolean archiveBefore(Connection connection, SqlScript script, String statement,
            MigrationOptions options) throws SQLException
    {
        String table = guard.resolveTable(statement);
        boolean dropTable = guard.isTableDrop(statement);
        List<String> archiveStatements = guard.buildArchive(connection, table,
                script.getCompactVersion(), dropTable, options.getArchiveMaxRows());
        if (archiveStatements == null)
        {
            throw new ServiceException("无法自动归档（未识别到表名、归档表已存在或表行数超过 "
                    + options.getArchiveMaxRows() + "），请备份后人工执行：" + preview(statement));
        }
        for (String archiveSql : archiveStatements)
        {
            execute(connection, archiveSql);
            log.warn("[schema-migration] 已归档留底：{}", archiveSql);
        }
        return dropTable;
    }

    private void execute(Connection connection, String statement) throws SQLException
    {
        try (Statement jdbcStatement = connection.createStatement())
        {
            jdbcStatement.execute(statement);
        }
    }

    /**
     * 试运行：不建版本表、不执行语句、不写记录，只把每个脚本的语句与风险等级打出来。
     *
     * <p>首次上线核对结构变更时使用，保证"看一眼日志"这个动作本身也不会改动数据库。</p>
     */
    private MigrationResult dryRun(Connection connection, String scope, List<SqlScript> scripts)
    {
        MigrationResult result = new MigrationResult(scope);
        Map<String, SchemaVersionRecord> existing = new LinkedHashMap<String, SchemaVersionRecord>();
        try
        {
            existing = versionRepository.load(connection, scope);
        }
        catch (Exception e)
        {
            log.warn("[schema-migration][dry-run] 版本表尚不存在，按全部脚本均未执行处理：{}", e.getMessage());
        }
        for (SqlScript script : scripts)
        {
            SchemaVersionRecord record = existing.get(script.getVersion());
            if (record != null && record.isSuccess())
            {
                log.warn("[schema-migration][dry-run] 已执行，跳过：{}", script.getFileName());
                result.increaseSkipped();
                continue;
            }
            printDryRun(script);
            result.increaseSkipped();
        }
        log.warn("[schema-migration][dry-run] 试运行结束，未改动任何数据库对象，共 {} 个脚本", scripts.size());
        return result;
    }

    private void printDryRun(SqlScript script)
    {
        log.warn("[schema-migration][dry-run] 将执行 {}（{}），共 {} 条语句：",
                script.getFileName(), script.getDescription(), script.getStatements().size());
        int index = 0;
        for (String statement : script.getStatements())
        {
            index++;
            log.warn("[schema-migration][dry-run]   {}. [{}] {}", index,
                    guard.classify(statement).name(), preview(statement));
        }
    }

    private void writeBaseline(Connection connection, String scope, String baselineVersion)
    {
        SchemaVersionRecord record = new SchemaVersionRecord();
        record.setVersion(baselineVersion);
        record.setScope(scope);
        record.setScript(SchemaVersionRepository.BASELINE_SCRIPT);
        record.setChecksum(null);
        record.setSuccess(true);
        record.setDurationMs(0L);
        versionRepository.save(connection, record);
        log.info("[schema-migration] 写入基线版本 {}（{}）：该版本之前的结构由部署 SQL 负责", baselineVersion, scope);
    }

    private SchemaVersionRecord buildRecord(String scope, SqlScript script, boolean success, String error,
            long duration)
    {
        SchemaVersionRecord record = new SchemaVersionRecord();
        record.setVersion(script.getVersion());
        record.setScope(scope);
        record.setScript(script.getFileName());
        record.setChecksum(script.getChecksum());
        record.setSuccess(success);
        record.setErrorMsg(error);
        record.setDurationMs(duration);
        return record;
    }

    private String preview(String statement)
    {
        if (statement == null)
        {
            return "";
        }
        String flat = statement.replaceAll("\\s+", " ").trim();
        return flat.length() > PREVIEW_LENGTH ? flat.substring(0, PREVIEW_LENGTH) + "..." : flat;
    }

    private String rootMessage(Throwable error)
    {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current)
        {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null ? current.getClass().getSimpleName() : message;
    }

    private boolean equals(String left, String right)
    {
        return left == null ? right == null : left.equals(right);
    }
}
