package com.iot.common.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 语句风险判定与执行前归档。
 *
 * <p>分三级：</p>
 * <ul>
 *   <li>AUTO：只增不减的语句（建表、加列、加索引、幂等 upsert、带条件的订正），直接执行；</li>
 *   <li>ARCHIVE：删列、删表、改列类型等会丢数据的语句，先整表留底再执行；</li>
 *   <li>FORBIDDEN：清空数据或改账号权限的语句，无论怎么配置都不自动执行。</li>
 * </ul>
 *
 * <p>判定基于语句全文而非仅首关键字，因此写在动态 SQL 字符串里的 ALTER 同样会被识别。</p>
 */
public class SqlStatementGuard
{
    /** 语句风险等级。 */
    public enum Risk
    {
        /** 只增不减，直接执行。 */
        AUTO,
        /** 会丢数据，先归档再执行。 */
        ARCHIVE,
        /** 清空数据或改权限，永不自动执行。 */
        FORBIDDEN
    }

    private static final Pattern DROP_TABLE = Pattern
            .compile("(?i)\\bdrop\\s+table\\s+(?:if\\s+exists\\s+)?`?([A-Za-z0-9_$]+)`?");

    private static final Pattern ALTER_TABLE = Pattern
            .compile("(?i)\\balter\\s+table\\s+`?([A-Za-z0-9_$]+)`?");

    private static final Pattern TRUNCATE = Pattern.compile("(?i)\\btruncate\\b");

    private static final Pattern DROP_DATABASE = Pattern.compile("(?i)\\bdrop\\s+(database|schema)\\b");

    private static final Pattern DROP_PARTITION = Pattern.compile("(?i)\\bdrop\\s+partition\\b");

    private static final Pattern PRIVILEGE = Pattern
            .compile("(?i)\\b(grant|revoke)\\b|\\b(create|alter|drop)\\s+user\\b");

    private static final Pattern LOAD_DATA = Pattern.compile("(?i)\\bload\\s+data\\b");

    private static final Pattern DELETE = Pattern.compile("(?i)^\\s*delete\\s+from\\b");

    private static final Pattern UPDATE = Pattern.compile("(?i)^\\s*update\\s+\\S+\\s+set\\b");

    private static final Pattern WHERE = Pattern.compile("(?i)\\bwhere\\b");

    private static final Pattern DROP_COLUMN = Pattern.compile("(?i)\\bdrop\\s+column\\b");

    private static final Pattern MODIFY_COLUMN = Pattern.compile("(?i)\\bmodify\\s+(column\\s+)?`?[A-Za-z0-9_$]+`?");

    private static final Pattern CHANGE_COLUMN = Pattern.compile("(?i)\\bchange\\s+(column\\s+)?`?[A-Za-z0-9_$]+`?");

    /** MySQL 表名上限 64，归档表名按此截断。 */
    private static final int MAX_TABLE_NAME_LENGTH = 64;

    private static final String ARCHIVE_PREFIX = "_bak_";

    /**
     * 判定单条语句的风险等级。
     */
    public Risk classify(String statement)
    {
        String sql = statement == null ? "" : statement;
        if (isForbidden(sql))
        {
            return Risk.FORBIDDEN;
        }
        if (isDestructive(sql))
        {
            return Risk.ARCHIVE;
        }
        return Risk.AUTO;
    }

    /** 是否属于"清空数据/改权限"的永久禁止项。 */
    public boolean isForbidden(String statement)
    {
        String sql = statement == null ? "" : statement;
        if (TRUNCATE.matcher(sql).find() || DROP_DATABASE.matcher(sql).find()
                || DROP_PARTITION.matcher(sql).find() || PRIVILEGE.matcher(sql).find()
                || LOAD_DATA.matcher(sql).find())
        {
            return true;
        }
        // 无 where 的 delete / update 等于全表覆盖，一律拒绝。
        if (DELETE.matcher(sql).find() || UPDATE.matcher(sql).find())
        {
            return !WHERE.matcher(sql).find();
        }
        return false;
    }

    /** 是否属于会丢数据但可归档的破坏性语句。 */
    public boolean isDestructive(String statement)
    {
        String sql = statement == null ? "" : statement;
        return DROP_TABLE.matcher(sql).find() || DROP_COLUMN.matcher(sql).find()
                || MODIFY_COLUMN.matcher(sql).find() || CHANGE_COLUMN.matcher(sql).find();
    }

    /** 是否为删表语句，删表用重命名留底，其余破坏性语句用整表快照。 */
    public boolean isTableDrop(String statement)
    {
        return DROP_TABLE.matcher(statement == null ? "" : statement).find();
    }

    /**
     * 从语句中提取被修改的表名，用于归档。取不到时返回 null，调用方应拒绝自动执行。
     */
    public String resolveTable(String statement)
    {
        String sql = statement == null ? "" : statement;
        Matcher dropTable = DROP_TABLE.matcher(sql);
        if (dropTable.find())
        {
            return dropTable.group(1);
        }
        Matcher alterTable = ALTER_TABLE.matcher(sql);
        if (alterTable.find())
        {
            return alterTable.group(1);
        }
        return null;
    }

    /**
     * 生成归档语句。
     *
     * <p>删表用重命名留底（零拷贝，可原样改回）；删列与改列用整表快照，保证被删列的数据仍可取回。
     * 单表行数超过阈值或归档目标已存在时返回 null，交由上层转人工处理。</p>
     *
     * @param connection     当前库连接
     * @param table          原始表名
     * @param compactVersion 紧凑版本号，如 2026123001
     * @param renameOnly     是否用重命名方式留底（删表时使用）
     * @param maxRows        允许整表快照的最大行数
     * @return 需要先执行的归档语句；无法自动归档时返回 null
     */
    public List<String> buildArchive(Connection connection, String table, String compactVersion,
            boolean renameOnly, int maxRows) throws SQLException
    {
        if (table == null)
        {
            return null;
        }
        String archiveName = buildArchiveName(table, compactVersion);
        if (tableExists(connection, archiveName))
        {
            return null;
        }
        List<String> statements = new ArrayList<String>();
        if (renameOnly)
        {
            statements.add("rename table `" + table + "` to `" + archiveName + "`");
            return statements;
        }
        if (countRows(connection, table) > maxRows)
        {
            return null;
        }
        statements.add("create table if not exists `" + archiveName + "` as select * from `" + table + "`");
        return statements;
    }

    /** 归档表名：原表名 + _bak_ + 紧凑版本号，超长时截断原表名部分。 */
    public String buildArchiveName(String table, String compactVersion)
    {
        String suffix = ARCHIVE_PREFIX + compactVersion;
        int limit = MAX_TABLE_NAME_LENGTH - suffix.length();
        String base = table.length() > limit ? table.substring(0, limit) : table;
        return base + suffix;
    }

    private boolean tableExists(Connection connection, String table) throws SQLException
    {
        String sql = "select count(1) from information_schema.TABLES"
                + " where TABLE_SCHEMA = DATABASE() and TABLE_NAME = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery())
            {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private long countRows(Connection connection, String table) throws SQLException
    {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("select count(1) from `" + table + "`"))
        {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}
