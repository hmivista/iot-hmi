package com.iot.common.core.tenant;

/**
 * 当前线程的租户上下文。
 *
 * <p>只允许在登录、HTTP 过滤器、MQTT 消费和后台任务的入口设置，并必须在
 * finally 中清理。不要使用 InheritableThreadLocal，避免线程池复用时串租户。</p>
 */
public final class TenantContext
{
    private static final ThreadLocal<String> DEPT_NO = new ThreadLocal<>();
    private static final ThreadLocal<String> DB_NAME = new ThreadLocal<>();

    private TenantContext()
    {
    }

    public static void set(String deptNo, String dbName)
    {
        if (deptNo == null || deptNo.trim().isEmpty())
        {
            throw new IllegalArgumentException("组织编号不能为空");
        }
        if (dbName == null || dbName.trim().isEmpty())
        {
            throw new IllegalArgumentException("租户数据库名不能为空");
        }
        DEPT_NO.set(deptNo);
        DB_NAME.set(dbName);
    }

    public static String getDeptNo()
    {
        return DEPT_NO.get();
    }

    public static String getDbName()
    {
        return DB_NAME.get();
    }

    public static boolean isTenant()
    {
        return getDbName() != null;
    }

    public static void clear()
    {
        DEPT_NO.remove();
        DB_NAME.remove();
    }
}
