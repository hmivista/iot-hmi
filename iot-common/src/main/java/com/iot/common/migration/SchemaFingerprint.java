package com.iot.common.migration;

import com.iot.common.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 主库结构指纹：把当前全部表的建表语句拼成一串取 MD5。
 *
 * <p>用途是给组织库批量同步做短路判断——重启时指纹没变就说明主库结构没动过，
 * 不必再逐个组织库扫一遍 information_schema。</p>
 *
 * <p>指纹写入 sys_config，随库走，不额外建表；人工备份表（*_bak_*）不参与计算，
 * 避免归档动作让指纹抖动。</p>
 */
@Component
public class SchemaFingerprint
{
    private static final Logger log = LoggerFactory.getLogger(SchemaFingerprint.class);

    /** 指纹在 sys_config 中的键名。 */
    public static final String CONFIG_KEY = "db.schema.fingerprint";

    private static final String EXCLUDE_CONTAINS = "_bak_";

    /**
     * 计算当前连接所属库的结构指纹。
     *
     * @return 32 位 MD5；库为空时返回 null
     */
    public String compute(Connection connection) throws SQLException
    {
        String database = connection.getCatalog();
        if (database == null || database.isEmpty())
        {
            return null;
        }
        List<String> tables = listTables(connection, database);
        StringBuilder builder = new StringBuilder(tables.size() * 256);
        for (String table : tables)
        {
            builder.append(table).append('|').append(showCreateTable(connection, database, table)).append('\n');
        }
        return digest(builder.toString());
    }

    /** 读取上次记录的指纹，sys_config 不存在或没有记录时返回 null。 */
    public String readStored(Connection connection)
    {
        String sql = "select config_value from sys_config where config_key = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, CONFIG_KEY);
            try (ResultSet rs = ps.executeQuery())
            {
                return rs.next() ? rs.getString(1) : null;
            }
        }
        catch (SQLException e)
        {
            log.warn("[schema-migration] 读取结构指纹失败，按未记录处理：{}", e.getMessage());
            return null;
        }
    }

    /** 写入指纹：先更新，未命中再插入，不依赖 config_key 是否建了唯一索引。 */
    public void store(Connection connection, String fingerprint)
    {
        if (fingerprint == null)
        {
            return;
        }
        String update = "update sys_config set config_value = ?, update_time = now() where config_key = ?";
        try (PreparedStatement ps = connection.prepareStatement(update))
        {
            ps.setString(1, fingerprint);
            ps.setString(2, CONFIG_KEY);
            if (ps.executeUpdate() > 0)
            {
                return;
            }
        }
        catch (SQLException e)
        {
            log.warn("[schema-migration] 更新结构指纹失败：{}", e.getMessage());
            return;
        }
        String insert = "insert into sys_config(config_name, config_key, config_value, config_type,"
                + " create_by, create_time, remark) values(?,?,?,?,?,now(),?)";
        try (PreparedStatement ps = connection.prepareStatement(insert))
        {
            ps.setString(1, "数据库结构指纹");
            ps.setString(2, CONFIG_KEY);
            ps.setString(3, fingerprint);
            ps.setString(4, "N");
            ps.setString(5, "system");
            ps.setString(6, "启动时自动维护，用于判断主库结构是否变化");
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            log.warn("[schema-migration] 写入结构指纹失败：{}", e.getMessage());
        }
    }

    private List<String> listTables(Connection connection, String database) throws SQLException
    {
        List<String> tables = new ArrayList<String>();
        String sql = "select TABLE_NAME from information_schema.TABLES"
                + " where TABLE_SCHEMA = ? and TABLE_TYPE = 'BASE TABLE' order by TABLE_NAME";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, database);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    String table = rs.getString(1);
                    if (!table.contains(EXCLUDE_CONTAINS))
                    {
                        tables.add(table);
                    }
                }
            }
        }
        return tables;
    }

    private String showCreateTable(Connection connection, String database, String table) throws SQLException
    {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "show create table `" + database + "`.`" + table + "`"))
        {
            return rs.next() ? rs.getString(2) : "";
        }
    }

    /** 内容 MD5，供指纹与脚本摘要共用。 */
    public static String digest(String content)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte value : bytes)
            {
                String hex = Integer.toHexString(value & 0xFF);
                if (hex.length() == 1)
                {
                    builder.append('0');
                }
                builder.append(hex);
            }
            return builder.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("计算结构指纹失败：" + e.getMessage());
        }
    }
}
