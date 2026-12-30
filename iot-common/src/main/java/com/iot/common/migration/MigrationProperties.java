package com.iot.common.migration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 数据库迁移配置，前缀 migration.*。
 *
 * <p>默认值为生产可用配置：启动即校验、失败即中止、脚本改动即报错、
 * 破坏性语句需归档、清空数据的语句永久禁止自动执行。</p>
 */
@Component
@ConfigurationProperties(prefix = "migration")
public class MigrationProperties
{
    /** 总开关，关闭后主库与组织库都不做任何迁移。 */
    private boolean enabled = true;

    /** 试运行：只打印将要执行的语句，不执行、不写版本记录。首次上线核对用。 */
    private boolean dryRun = false;

    /** 主库脚本失败是否中止启动。true 时宁可起不来，也不带半套结构对外服务。 */
    private boolean failFast = true;

    /** 已执行脚本内容被改动是否视为错误。 */
    private boolean strict = true;

    /**
     * 已执行脚本内容与版本表记录不一致时的处理策略。
     *
     * <ul>
     *   <li>repair（默认）：自动把版本表里的校验值对齐到当前脚本，只告警不中止，脚本不重跑；</li>
     *   <li>fail：视为错误，strict=true 时中止启动，需要人工处理；</li>
     *   <li>ignore：仅打印告警，不改版本表。</li>
     * </ul>
     */
    private String checksumMismatchPolicy = "repair";

    /** 基线版本：版本表为空时写入该版本，表示此版本之前的结构由部署 SQL 负责。 */
    private String baselineVersion = "20261230_00";

    /** 获取迁移全局锁的等待秒数，避免多实例同时升级。 */
    private int lockTimeoutSeconds = 60;

    /** 单表行数超过该值时不做整表归档，改为人工执行，避免启动期长时间拷贝大表。 */
    private int archiveMaxRows = 200000;

    /** 是否允许自动执行清空数据的语句。生产环境不应开启。 */
    private boolean allowDataWipe = false;

    private final Master master = new Master();

    private final Tenant tenant = new Tenant();

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public boolean isDryRun()
    {
        return dryRun;
    }

    public void setDryRun(boolean dryRun)
    {
        this.dryRun = dryRun;
    }

    public boolean isFailFast()
    {
        return failFast;
    }

    public void setFailFast(boolean failFast)
    {
        this.failFast = failFast;
    }

    public boolean isStrict()
    {
        return strict;
    }

    public void setStrict(boolean strict)
    {
        this.strict = strict;
    }

    public String getChecksumMismatchPolicy()
    {
        return checksumMismatchPolicy;
    }

    public void setChecksumMismatchPolicy(String checksumMismatchPolicy)
    {
        this.checksumMismatchPolicy = checksumMismatchPolicy;
    }

    public String getBaselineVersion()
    {
        return baselineVersion;
    }

    public void setBaselineVersion(String baselineVersion)
    {
        this.baselineVersion = baselineVersion;
    }

    public int getLockTimeoutSeconds()
    {
        return lockTimeoutSeconds;
    }

    public void setLockTimeoutSeconds(int lockTimeoutSeconds)
    {
        this.lockTimeoutSeconds = lockTimeoutSeconds;
    }

    public int getArchiveMaxRows()
    {
        return archiveMaxRows;
    }

    public void setArchiveMaxRows(int archiveMaxRows)
    {
        this.archiveMaxRows = archiveMaxRows;
    }

    public boolean isAllowDataWipe()
    {
        return allowDataWipe;
    }

    public void setAllowDataWipe(boolean allowDataWipe)
    {
        this.allowDataWipe = allowDataWipe;
    }

    public Master getMaster()
    {
        return master;
    }

    public Tenant getTenant()
    {
        return tenant;
    }

    /** 主库脚本位置。 */
    public static class Master
    {
        private String location = "classpath:db/migration/master";

        public String getLocation()
        {
            return location;
        }

        public void setLocation(String location)
        {
            this.location = location;
        }
    }

    /** 组织库脚本与批量下发。 */
    public static class Tenant
    {
        /** 是否在启动后自动向所有组织库下发脚本。 */
        private boolean enabled = true;

        private String location = "classpath:db/migration/tenant";

        /** 允许失败的组织库数量，超过后不记录结构指纹，下次启动重试。 */
        private int maxFailures = 0;

        /**
         * 组织库下发并发度。1 为串行（默认，最稳）。
         * 组织库较多时可调到 2~4 缩短整体耗时，运行期会裁剪到 1~8，避免打满主库连接池。
         */
        private int concurrency = 1;

        public boolean isEnabled()
        {
            return enabled;
        }

        public void setEnabled(boolean enabled)
        {
            this.enabled = enabled;
        }

        public String getLocation()
        {
            return location;
        }

        public void setLocation(String location)
        {
            this.location = location;
        }

        public int getMaxFailures()
        {
            return maxFailures;
        }

        public void setMaxFailures(int maxFailures)
        {
            this.maxFailures = maxFailures;
        }

        public int getConcurrency()
        {
            return concurrency;
        }

        public void setConcurrency(int concurrency)
        {
            this.concurrency = concurrency;
        }
    }
}
