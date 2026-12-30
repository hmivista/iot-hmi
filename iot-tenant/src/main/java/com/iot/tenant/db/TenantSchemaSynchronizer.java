package com.iot.tenant.db;

import com.iot.common.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 以主库为唯一事实来源，克隆/增量同步租户库结构。
 *
 * <p>解决的问题：租户库结构不再依赖随代码发布的 SQL 脚本，主库改表后
 * 新建组织自动与主库一致，存量组织可通过同步接口增量补齐。</p>
 *
 * <p>边界：只做「建表 + 加列 + 加索引」的增量收敛，不自动删表、删列、
 * 改列类型。这类破坏性变更仍需人工评估后执行。</p>
 */
@Component
public class TenantSchemaSynchronizer
{
    private static final Logger log = LoggerFactory.getLogger(TenantSchemaSynchronizer.class);

    /** 不进入租户库的表：设备历史时序、代码生成、平台级表。 */
    private static final String[] EXCLUDE_PREFIX = {
            "iot_device_history_", "gen_table", "sys_tenant_", "qrtz_", "QRTZ_"
    };

    /** 平台级/日志表按表名精确排除。 */
    private static final String[] EXCLUDE_EXACT = {
            "sys_region", "sys_oper_log", "sys_logininfor", "sys_job_log"
    };

    /** 名字里带 _bak 的一律视为人工备份表，不进租户库。 */
    private static final String EXCLUDE_CONTAINS = "_bak";

    /** 需要从主库复制基础数据的表；值为可选的 where 条件。 */
    private static final Map<String, String> SEED_TABLES = new LinkedHashMap<String, String>();

    static
    {
        SEED_TABLES.put("sys_menu", null);
        SEED_TABLES.put("sys_dict_type", null);
        SEED_TABLES.put("sys_dict_data", null);
        SEED_TABLES.put("sys_config", null);
        SEED_TABLES.put("sys_post", null);
        // 平台管理员角色不进租户库，只带角色 2（普通角色）。
        SEED_TABLES.put("sys_role", "role_id = 2");
    }

    /**
     * 同步结构与基础数据。
     *
     * @param masterConn 主库连接（用于读 SHOW CREATE TABLE 与基础数据）
     * @param masterDb   主库库名
     * @param tenantConn 租户库连接
     * @param tenantDb   租户库库名
     */
    public SyncSummary sync(Connection masterConn, String masterDb, Connection tenantConn, String tenantDb)
    {
        validate(masterDb);
        validate(tenantDb);
        SyncSummary summary = new SyncSummary();
        List<String> masterTables = listTables(masterConn, masterDb);
        if (masterTables.isEmpty())
        {
            throw new ServiceException("主库未读取到任何表，请检查数据源配置");
        }
        Set<String> tenantTables = new LinkedHashSet<String>(listTables(tenantConn, tenantDb));
        for (String table : masterTables)
        {
            if (isExcluded(table))
            {
                summary.skippedTables++;
                continue;
            }
            if (!tenantTables.contains(table))
            {
                createTable(masterConn, masterDb, tenantConn, tenantDb, table);
                summary.createdTables++;
            }
            else
            {
                summary.addedColumns += addMissingColumns(masterConn, masterDb, tenantConn, tenantDb, table,
                        summary);
                summary.addedIndexes += addMissingIndexes(masterConn, masterDb, tenantConn, tenantDb, table,
                        summary);
            }
        }
        summary.copiedRows = copySeedData(masterConn, masterDb, tenantConn, tenantDb, summary);
        log.info("tenant schema synced: masterDb={}, tenantDb={}, {}", masterDb, tenantDb, summary.describe());
        return summary;
    }

    /** 主库建表语句在租户库重放，字符集/排序规则/索引随之继承，避免两库排序规则不一致。 */
    private void createTable(Connection masterConn, String masterDb, Connection tenantConn, String tenantDb,
            String table)
    {
        String ddl = showCreateTable(masterConn, masterDb, table);
        String source = "CREATE TABLE " + quote(table);
        int index = ddl.indexOf(source);
        if (index < 0)
        {
            throw new ServiceException("无法解析主库建表语句：" + table);
        }
        String target = "CREATE TABLE " + quote(tenantDb) + "." + quote(table);
        String rewritten = ddl.substring(0, index) + target + ddl.substring(index + source.length());
        try (Statement statement = tenantConn.createStatement())
        {
            statement.execute(rewritten);
        }
        catch (SQLException e)
        {
            log.error("create tenant table failed: tenantDb={}, table={}", tenantDb, table, e);
            throw new ServiceException("创建租户表失败：" + table + "，" + e.getMessage());
        }
    }

    private String showCreateTable(Connection masterConn, String masterDb, String table)
    {
        String sql = "show create table " + quote(masterDb) + "." + quote(table);
        try (Statement statement = masterConn.createStatement();
             ResultSet rs = statement.executeQuery(sql))
        {
            if (rs.next())
            {
                return rs.getString(2);
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取主库表结构失败：" + table + "，" + e.getMessage());
        }
        throw new ServiceException("读取主库表结构失败：" + table);
    }

    /** 补列：按 information_schema 元数据生成 ADD COLUMN，顺序与主库一致（追加到末尾）。 */
    private int addMissingColumns(Connection masterConn, String masterDb, Connection tenantConn, String tenantDb,
            String table, SyncSummary summary)
    {
        Map<String, ColumnMeta> masterColumns = loadColumns(masterConn, masterDb, table);
        Map<String, ColumnMeta> tenantColumns = loadColumns(tenantConn, tenantDb, table);
        int added = 0;
        for (Map.Entry<String, ColumnMeta> entry : masterColumns.entrySet())
        {
            if (tenantColumns.containsKey(entry.getKey()))
            {
                continue;
            }
            ColumnMeta column = entry.getValue();
            String sql = "alter table " + quote(tenantDb) + "." + quote(table) + " add column "
                    + column.toDefinition();
            try (Statement statement = tenantConn.createStatement())
            {
                statement.execute(sql);
                added++;
                log.info("tenant column added: {}.{}.{}", tenantDb, table, column.name);
            }
            catch (SQLException e)
            {
                String warning = "补列失败 " + table + "." + column.name + "：" + e.getMessage();
                summary.warnings.add(warning);
                log.warn(warning);
            }
        }
        return added;
    }

    /** 补索引：只加不减，主库删掉的索引不会自动删除。 */
    private int addMissingIndexes(Connection masterConn, String masterDb, Connection tenantConn, String tenantDb,
            String table, SyncSummary summary)
    {
        Map<String, IndexMeta> masterIndexes = loadIndexes(masterConn, masterDb, table);
        Map<String, IndexMeta> tenantIndexes = loadIndexes(tenantConn, tenantDb, table);
        int added = 0;
        for (Map.Entry<String, IndexMeta> entry : masterIndexes.entrySet())
        {
            IndexMeta index = entry.getValue();
            if (tenantIndexes.containsKey(entry.getKey()))
            {
                continue;
            }
            String sql = "alter table " + quote(tenantDb) + "." + quote(table) + " add "
                    + (index.unique ? "unique key " : "key ") + quote(index.name) + " (" + index.columns + ")";
            try (Statement statement = tenantConn.createStatement())
            {
                statement.execute(sql);
                added++;
                log.info("tenant index added: {}.{}.{}", tenantDb, table, index.name);
            }
            catch (SQLException e)
            {
                String warning = "补索引失败 " + table + "." + index.name + "：" + e.getMessage();
                summary.warnings.add(warning);
                log.warn(warning);
            }
        }
        return added;
    }

    /** 基础数据按「主库查、租户库 insert ignore 写」，跨实例也成立，重复执行不会产生重复数据。 */
    private int copySeedData(Connection masterConn, String masterDb, Connection tenantConn, String tenantDb,
            SyncSummary summary)
    {
        int copied = 0;
        for (Map.Entry<String, String> entry : SEED_TABLES.entrySet())
        {
            String table = entry.getKey();
            if (!tableExists(masterConn, masterDb, table) || !tableExists(tenantConn, tenantDb, table))
            {
                summary.warnings.add("基础数据表不存在，已跳过：" + table);
                continue;
            }
            copied += copyTableRows(masterConn, masterDb, tenantConn, tenantDb, table, entry.getValue(), summary);
        }
        return copied;
    }

    private int copyTableRows(Connection masterConn, String masterDb, Connection tenantConn, String tenantDb,
            String table, String where, SyncSummary summary)
    {
        String select = "select * from " + quote(masterDb) + "." + quote(table)
                + (where == null ? "" : " where " + where);
        int total = 0;
        try (Statement statement = masterConn.createStatement();
             ResultSet rs = statement.executeQuery(select))
        {
            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();
            StringBuilder columns = new StringBuilder();
            StringBuilder holders = new StringBuilder();
            for (int i = 1; i <= columnCount; i++)
            {
                if (i > 1)
                {
                    columns.append(',');
                    holders.append(',');
                }
                columns.append(quote(meta.getColumnName(i)));
                holders.append('?');
            }
            String insert = "insert ignore into " + quote(tenantDb) + "." + quote(table)
                    + " (" + columns + ") values (" + holders + ")";
            try (PreparedStatement ps = tenantConn.prepareStatement(insert))
            {
                int batch = 0;
                while (rs.next())
                {
                    for (int i = 1; i <= columnCount; i++)
                    {
                        ps.setObject(i, rs.getObject(i));
                    }
                    ps.addBatch();
                    batch++;
                    if (batch >= 500)
                    {
                        total += executeBatch(ps, summary, table);
                        batch = 0;
                    }
                }
                if (batch > 0)
                {
                    total += executeBatch(ps, summary, table);
                }
            }
        }
        catch (SQLException e)
        {
            String warning = "复制基础数据失败 " + table + "：" + e.getMessage();
            summary.warnings.add(warning);
            log.warn(warning);
        }
        return total;
    }

    private int executeBatch(PreparedStatement ps, SyncSummary summary, String table)
    {
        try
        {
            int[] rows = ps.executeBatch();
            int affected = 0;
            for (int row : rows)
            {
                affected += row > 0 ? row : 0;
            }
            return affected;
        }
        catch (SQLException e)
        {
            summary.warnings.add("批量写入失败 " + table + "：" + e.getMessage());
            log.warn("seed batch failed: table={}", table, e);
            return 0;
        }
    }

    private Map<String, ColumnMeta> loadColumns(Connection connection, String schema, String table)
    {
        String sql = "select column_name, column_type, is_nullable, column_default, extra, column_comment "
                + "from information_schema.columns where table_schema = ? and table_name = ? "
                + "order by ordinal_position";
        Map<String, ColumnMeta> columns = new LinkedHashMap<String, ColumnMeta>();
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    ColumnMeta column = new ColumnMeta();
                    column.name = rs.getString(1);
                    column.type = rs.getString(2);
                    column.nullable = "YES".equalsIgnoreCase(rs.getString(3));
                    column.columnDefault = rs.getString(4);
                    column.extra = rs.getString(5);
                    column.comment = rs.getString(6);
                    columns.put(column.name, column);
                }
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取表字段失败：" + schema + "." + table + "，" + e.getMessage());
        }
        return columns;
    }

    private Map<String, IndexMeta> loadIndexes(Connection connection, String schema, String table)
    {
        String sql = "select index_name, non_unique, column_name, sub_part "
                + "from information_schema.statistics where table_schema = ? and table_name = ? "
                + "order by index_name, seq_in_index";
        Map<String, IndexMeta> indexes = new LinkedHashMap<String, IndexMeta>();
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    String name = rs.getString(1);
                    if ("PRIMARY".equalsIgnoreCase(name))
                    {
                        continue;
                    }
                    IndexMeta index = indexes.get(name);
                    if (index == null)
                    {
                        index = new IndexMeta();
                        index.name = name;
                        index.unique = rs.getInt(2) == 0;
                        indexes.put(name, index);
                    }
                    String column = quote(rs.getString(3));
                    int subPart = rs.getInt(4);
                    if (!rs.wasNull())
                    {
                        column = column + "(" + subPart + ")";
                    }
                    index.columns = index.columns == null ? column : index.columns + "," + column;
                }
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取表索引失败：" + schema + "." + table + "，" + e.getMessage());
        }
        return indexes;
    }

    private List<String> listTables(Connection connection, String schema)
    {
        String sql = "select table_name from information_schema.tables "
                + "where table_schema = ? and table_type = 'BASE TABLE' order by table_name";
        List<String> tables = new ArrayList<String>();
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    tables.add(rs.getString(1));
                }
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取表清单失败：" + schema + "，" + e.getMessage());
        }
        return tables;
    }

    private boolean tableExists(Connection connection, String schema, String table)
    {
        String sql = "select count(1) from information_schema.tables where table_schema = ? and table_name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery())
            {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("检查表是否存在失败：" + schema + "." + table + "，" + e.getMessage());
        }
    }

    private boolean isExcluded(String table)
    {
        String lower = table.toLowerCase();
        for (String prefix : EXCLUDE_PREFIX)
        {
            if (lower.startsWith(prefix.toLowerCase()))
            {
                return true;
            }
        }
        for (String exact : EXCLUDE_EXACT)
        {
            if (lower.equals(exact.toLowerCase()))
            {
                return true;
            }
        }
        return lower.contains(EXCLUDE_CONTAINS);
    }

    private void validate(String schema)
    {
        if (schema == null || !schema.matches("^[A-Za-z0-9_]{1,64}$"))
        {
            throw new ServiceException("非法数据库名：" + schema);
        }
    }

    static String quote(String identifier)
    {
        return "`" + identifier.replace("`", "``") + "`";
    }

    private static class ColumnMeta
    {
        private String name;
        private String type;
        private boolean nullable;
        private String columnDefault;
        private String extra;
        private String comment;

        private String toDefinition()
        {
            StringBuilder sb = new StringBuilder();
            sb.append(TenantSchemaSynchronizer.quote(name)).append(' ').append(type);
            if ("auto_increment".equalsIgnoreCase(extra))
            {
                sb.append(" NOT NULL AUTO_INCREMENT");
                return sb.toString();
            }
            sb.append(nullable ? " NULL" : " NOT NULL");
            String defaultValue = formatDefault();
            if (defaultValue != null)
            {
                sb.append(" DEFAULT ").append(defaultValue);
            }
            if (extra != null && extra.toLowerCase().contains("on update"))
            {
                sb.append(' ').append(extra);
            }
            if (comment != null && !comment.isEmpty())
            {
                sb.append(" COMMENT '").append(comment.replace("'", "''")).append('\'');
            }
            return sb.toString();
        }

        /** information_schema 的默认值不带引号，这里按类型还原；current_timestamp 之类保持原样。 */
        private String formatDefault()
        {
            if (columnDefault == null)
            {
                return nullable ? "NULL" : null;
            }
            String lower = columnDefault.toLowerCase();
            if (lower.startsWith("current_timestamp") || lower.startsWith("now(") || "null".equals(lower))
            {
                return "null".equals(lower) ? "NULL" : columnDefault;
            }
            String typeLower = type.toLowerCase();
            if (typeLower.contains("char") || typeLower.contains("text") || typeLower.contains("date")
                    || typeLower.contains("time") || typeLower.contains("enum") || typeLower.contains("set")
                    || typeLower.contains("json"))
            {
                return "'" + columnDefault.replace("'", "''") + "'";
            }
            return columnDefault;
        }
    }

    private static class IndexMeta
    {
        private String name;
        private boolean unique;
        private String columns;
    }

    /** 同步结果摘要，用于日志与接口返回。 */
    public static class SyncSummary
    {
        private int createdTables;
        private int addedColumns;
        private int addedIndexes;
        private int copiedRows;
        private int skippedTables;
        private final List<String> warnings = new ArrayList<String>();

        public String describe()
        {
            return "建表 " + createdTables + "，补列 " + addedColumns + "，补索引 " + addedIndexes
                    + "，复制基础数据 " + copiedRows + " 行，跳过表 " + skippedTables
                    + (warnings.isEmpty() ? "" : "，警告 " + warnings.size() + " 条");
        }

        public int getCreatedTables() { return createdTables; }
        public int getAddedColumns() { return addedColumns; }
        public int getAddedIndexes() { return addedIndexes; }
        public int getCopiedRows() { return copiedRows; }
        public int getSkippedTables() { return skippedTables; }
        public List<String> getWarnings() { return warnings; }
    }
}
