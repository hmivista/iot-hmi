package com.iot.common.migration;

import com.iot.common.exception.ServiceException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 版本表 sys_schema_version 的访问层。
 *
 * <p>表结构在主库与每个组织库中各有一份（组织库由结构同步自动克隆），
 * scope 区分主库记录与组织库记录，两处互不干扰。</p>
 */
public class SchemaVersionRepository
{
    public static final String TABLE_NAME = "sys_schema_version";

    public static final String SCOPE_MASTER = "master";

    public static final String SCOPE_TENANT = "tenant";

    /** 基线记录的脚本名，表示该版本之前的结构由部署 SQL 负责。 */
    public static final String BASELINE_SCRIPT = "<baseline>";

    private static final String CREATE_TABLE_SQL = "CREATE TABLE IF NOT EXISTS `sys_schema_version` ("
            + "`version` varchar(32) NOT NULL COMMENT '版本号，格式 yyyyMMdd_NN',"
            + "`scope` varchar(16) NOT NULL DEFAULT 'master' COMMENT 'master=平台主库 tenant=组织库',"
            + "`script` varchar(255) DEFAULT NULL COMMENT '脚本文件名',"
            + "`checksum` varchar(64) DEFAULT NULL COMMENT '脚本内容MD5',"
            + "`success` tinyint NOT NULL DEFAULT 1 COMMENT '1成功 0失败',"
            + "`error_msg` varchar(1000) DEFAULT NULL COMMENT '失败语句与原因',"
            + "`duration_ms` int DEFAULT NULL COMMENT '执行耗时毫秒',"
            + "`executed_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',"
            + "PRIMARY KEY (`version`,`scope`)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据库结构与数据版本记录'";

    /** 表不存在时创建。组织库首次同步前也可能没有这张表，因此每次执行前都兜底调用。 */
    public void ensureTable(Connection connection)
    {
        try (Statement statement = connection.createStatement())
        {
            statement.execute(CREATE_TABLE_SQL);
        }
        catch (SQLException e)
        {
            throw new ServiceException("创建版本表失败：" + e.getMessage());
        }
    }

    /**
     * 读取某范围内已登记的版本。
     *
     * @return 版本号 -&gt; 记录，按版本号升序
     */
    public Map<String, SchemaVersionRecord> load(Connection connection, String scope)
    {
        Map<String, SchemaVersionRecord> records = new LinkedHashMap<String, SchemaVersionRecord>();
        String sql = "select version, scope, script, checksum, success, error_msg, duration_ms, executed_at"
                + " from `" + TABLE_NAME + "` where scope = ? order by version";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, scope);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    SchemaVersionRecord record = new SchemaVersionRecord();
                    record.setVersion(rs.getString("version"));
                    record.setScope(rs.getString("scope"));
                    record.setScript(rs.getString("script"));
                    record.setChecksum(rs.getString("checksum"));
                    record.setSuccess(rs.getInt("success") == 1);
                    record.setErrorMsg(rs.getString("error_msg"));
                    record.setDurationMs(rs.getLong("duration_ms"));
                    record.setExecutedAt(rs.getTimestamp("executed_at"));
                    records.put(record.getVersion(), record);
                }
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取版本记录失败：" + e.getMessage());
        }
        return records;
    }

    /** 写入或覆盖一条记录，同一版本重复执行时保留最后一次结果。 */
    public void save(Connection connection, SchemaVersionRecord record)
    {
        String sql = "insert into `" + TABLE_NAME + "`"
                + "(version, scope, script, checksum, success, error_msg, duration_ms, executed_at)"
                + " values(?,?,?,?,?,?,?,?)"
                + " on duplicate key update script=values(script), checksum=values(checksum),"
                + " success=values(success), error_msg=values(error_msg), duration_ms=values(duration_ms),"
                + " executed_at=values(executed_at)";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, record.getVersion());
            ps.setString(2, record.getScope());
            ps.setString(3, record.getScript());
            ps.setString(4, record.getChecksum());
            ps.setInt(5, record.isSuccess() ? 1 : 0);
            ps.setString(6, truncate(record.getErrorMsg(), 1000));
            ps.setLong(7, record.getDurationMs());
            ps.setTimestamp(8, new Timestamp(System.currentTimeMillis()));
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("写入版本记录失败：" + e.getMessage());
        }
    }

    /**
     * 只更新校验值，用于已执行脚本内容被改动后自动对齐，避免人工执行 SQL 修版本表。
     *
     * <p>只动 checksum 一列，不改 success / executed_at，脚本不会因此重跑。</p>
     */
    public void updateChecksum(Connection connection, String scope, String version, String checksum)
    {
        String sql = "update `" + TABLE_NAME + "` set checksum = ? where version = ? and scope = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, checksum);
            ps.setString(2, version);
            ps.setString(3, scope);
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("更新版本记录校验值失败：" + e.getMessage());
        }
    }

    /** 删除一条记录，用于人工要求重跑某个版本。 */
    public void delete(Connection connection, String version, String scope)
    {
        String sql = "delete from `" + TABLE_NAME + "` where version = ? and scope = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, version);
            ps.setString(2, scope);
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("删除版本记录失败：" + e.getMessage());
        }
    }

    /** 版本表是否为空，用于判断是否需要写入基线记录。 */
    public boolean isEmpty(Connection connection, String scope)
    {
        String sql = "select count(1) from `" + TABLE_NAME + "` where scope = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, scope);
            try (ResultSet rs = ps.executeQuery())
            {
                return rs.next() && rs.getInt(1) == 0;
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("检查版本表失败：" + e.getMessage());
        }
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
