package com.iot.common.migration;

import com.iot.common.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 迁移全局锁，基于 MySQL 会话级 GET_LOCK。
 *
 * <p>多实例同时启动时只允许一个执行 DDL，其余实例等待锁释放后再读版本表，
 * 读到已登记即直接跳过，不会重复建表。连接断开时 MySQL 自动释放锁，
 * 不存在锁残留需要人工清理的问题。</p>
 */
public class MigrationLock
{
    private static final Logger log = LoggerFactory.getLogger(MigrationLock.class);

    /** 主库迁移锁名。 */
    public static final String MASTER_LOCK = "iot:schema:migration";

    /** 组织库批量下发锁名。 */
    public static final String TENANT_LOCK = "iot:schema:tenant";

    /**
     * 尝试获取锁。
     *
     * @param seconds 最长等待秒数
     * @return true 获取成功；false 超时未获取到
     */
    public boolean tryLock(Connection connection, String name, int seconds) throws SQLException
    {
        String sql = "select get_lock(?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, name);
            ps.setInt(2, seconds);
            try (ResultSet rs = ps.executeQuery())
            {
                int result = rs.next() ? rs.getInt(1) : 0;
                boolean locked = result == 1;
                if (!locked)
                {
                    log.warn("[schema-migration] 未获取到迁移锁 {}，可能有其他实例正在执行升级", name);
                }
                return locked;
            }
        }
    }

    /** 释放锁，失败只记日志，不影响主流程。 */
    public void unlock(Connection connection, String name)
    {
        try (PreparedStatement ps = connection.prepareStatement("select release_lock(?)"))
        {
            ps.setString(1, name);
            ps.executeQuery();
        }
        catch (SQLException e)
        {
            log.warn("[schema-migration] 释放迁移锁 {} 失败：{}", name, e.getMessage());
        }
    }

    /** 获取锁失败时统一抛出可读异常。 */
    public ServiceException lockTimeout(String name, int seconds)
    {
        return new ServiceException("等待数据库迁移锁超时（" + name + "，" + seconds
                + " 秒），可能有其他实例正在升级，请稍后重启本实例");
    }
}
