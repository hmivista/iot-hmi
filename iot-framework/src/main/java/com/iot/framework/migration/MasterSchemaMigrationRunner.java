package com.iot.framework.migration;

import com.iot.common.exception.ServiceException;
import com.iot.common.migration.MigrationLock;
import com.iot.common.migration.MigrationOptions;
import com.iot.common.migration.MigrationProperties;
import com.iot.common.migration.MigrationResult;
import com.iot.common.migration.SchemaMigrator;
import com.iot.common.migration.SchemaVersionRepository;
import com.iot.common.migration.SqlScript;
import com.iot.common.migration.SqlScriptLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

/**
 * 主库结构升级入口：随 jar 启动执行主库脚本。
 *
 * <p>执行时机早于端口对外服务（ApplicationRunner 在容器刷新完成后、应用就绪事件之前），
 * 因此主库结构一定先于任何业务请求到位。失败时按 failFast 抛异常中断启动。</p>
 */
@Component
@Order(0)
public class MasterSchemaMigrationRunner implements ApplicationRunner
{
    private static final Logger log = LoggerFactory.getLogger(MasterSchemaMigrationRunner.class);

    /** 主库连接只用于结构与基础数据，不参与路由。 */
    @Resource(name = "masterDataSource")
    private DataSource masterDataSource;

    @Resource
    private MigrationProperties migrationProperties;

    @Resource
    private SqlScriptLoader sqlScriptLoader;

    @Resource
    private SchemaMigrator schemaMigrator;

    @Override
    public void run(ApplicationArguments args)
    {
        if (!migrationProperties.isEnabled())
        {
            log.info("[schema-migration] 主库迁移已关闭（migration.enabled=false）");
            return;
        }
        long start = System.currentTimeMillis();
        List<SqlScript> scripts = sqlScriptLoader.load(migrationProperties.getMaster().getLocation());
        MigrationLock lock = new MigrationLock();
        try (Connection connection = masterDataSource.getConnection())
        {
            if (!lock.tryLock(connection, MigrationLock.MASTER_LOCK, migrationProperties.getLockTimeoutSeconds()))
            {
                throw lock.lockTimeout(MigrationLock.MASTER_LOCK, migrationProperties.getLockTimeoutSeconds());
            }
            try
            {
                MigrationResult result = schemaMigrator.migrate(connection, SchemaVersionRepository.SCOPE_MASTER,
                        scripts, MigrationOptions.of(migrationProperties), migrationProperties.getBaselineVersion());
                log.info("[schema-migration] 主库升级结束，耗时 {} ms，{}", System.currentTimeMillis() - start,
                        result.describe());
            }
            finally
            {
                lock.unlock(connection, MigrationLock.MASTER_LOCK);
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("主库结构升级失败：" + e.getMessage());
        }
    }
}
