package com.iot.common.migration;

/**
 * 单次迁移的执行选项。
 *
 * <p>由 {@link MigrationProperties} 转成不可变的执行参数，执行器不直接读配置对象，
 * 便于单测时构造任意组合，也避免运行期配置被意外改动。</p>
 */
public class MigrationOptions
{
    /** 已执行脚本校验值不一致：自动对齐版本表，不中止。 */
    public static final String POLICY_REPAIR = "repair";

    /** 已执行脚本校验值不一致：视为错误，strict 时中止启动。 */
    public static final String POLICY_FAIL = "fail";

    /** 已执行脚本校验值不一致：仅告警，不改版本表。 */
    public static final String POLICY_IGNORE = "ignore";

    private final boolean dryRun;
    private final boolean failFast;
    private final boolean strict;
    private final boolean allowDataWipe;
    private final int archiveMaxRows;
    private final String checksumMismatchPolicy;

    public MigrationOptions(boolean dryRun, boolean failFast, boolean strict, boolean allowDataWipe,
            int archiveMaxRows)
    {
        this(dryRun, failFast, strict, allowDataWipe, archiveMaxRows, POLICY_REPAIR);
    }

    public MigrationOptions(boolean dryRun, boolean failFast, boolean strict, boolean allowDataWipe,
            int archiveMaxRows, String checksumMismatchPolicy)
    {
        this.dryRun = dryRun;
        this.failFast = failFast;
        this.strict = strict;
        this.allowDataWipe = allowDataWipe;
        this.archiveMaxRows = archiveMaxRows;
        this.checksumMismatchPolicy = normalize(checksumMismatchPolicy);
    }

    public static MigrationOptions of(MigrationProperties properties)
    {
        return new MigrationOptions(properties.isDryRun(), properties.isFailFast(), properties.isStrict(),
                properties.isAllowDataWipe(), properties.getArchiveMaxRows(),
                properties.getChecksumMismatchPolicy());
    }

    /** 策略值容错：不认识的值按自动对齐处理，避免配置笔误把服务卡在启动阶段。 */
    private static String normalize(String policy)
    {
        if (policy == null)
        {
            return POLICY_REPAIR;
        }
        String value = policy.trim().toLowerCase();
        if (POLICY_FAIL.equals(value) || POLICY_IGNORE.equals(value) || POLICY_REPAIR.equals(value))
        {
            return value;
        }
        return POLICY_REPAIR;
    }

    public boolean isDryRun()
    {
        return dryRun;
    }

    public boolean isFailFast()
    {
        return failFast;
    }

    public boolean isStrict()
    {
        return strict;
    }

    public boolean isAllowDataWipe()
    {
        return allowDataWipe;
    }

    public int getArchiveMaxRows()
    {
        return archiveMaxRows;
    }

    public String getChecksumMismatchPolicy()
    {
        return checksumMismatchPolicy;
    }

    /** 不一致时自动对齐版本表校验值。 */
    public boolean isRepairChecksumOnMismatch()
    {
        return POLICY_REPAIR.equals(checksumMismatchPolicy);
    }

    /** 不一致时直接视为错误。 */
    public boolean isFailOnChecksumMismatch()
    {
        return POLICY_FAIL.equals(checksumMismatchPolicy);
    }
}
