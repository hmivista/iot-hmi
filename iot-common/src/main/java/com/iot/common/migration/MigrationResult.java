package com.iot.common.migration;

import java.util.ArrayList;
import java.util.List;

/**
 * 一次迁移的执行结果，用于日志摘要与接口返回。
 */
public class MigrationResult
{
    private final String scope;

    private final List<String> executedVersions = new ArrayList<String>();

    /** 因含禁止自动执行的语句而整体跳过的版本，需要人工处理。 */
    private final List<String> blockedVersions = new ArrayList<String>();

    private int skippedCount;

    private String failedVersion;

    private String failedError;

    public MigrationResult(String scope)
    {
        this.scope = scope;
    }

    public void addExecuted(String version)
    {
        executedVersions.add(version);
    }

    public void increaseSkipped()
    {
        skippedCount++;
    }

    public void addBlocked(String version)
    {
        blockedVersions.add(version);
    }

    public List<String> getBlockedVersions()
    {
        return blockedVersions;
    }

    public void markFailed(String version, String error)
    {
        this.failedVersion = version;
        this.failedError = error;
    }

    public String getScope()
    {
        return scope;
    }

    public List<String> getExecutedVersions()
    {
        return executedVersions;
    }

    public int getSkippedCount()
    {
        return skippedCount;
    }

    public String getFailedVersion()
    {
        return failedVersion;
    }

    public String getFailedError()
    {
        return failedError;
    }

    public boolean isFailed()
    {
        return failedVersion != null;
    }

    public boolean isChanged()
    {
        return !executedVersions.isEmpty();
    }

    /** 运维可读的一行摘要，直接进日志。 */
    public String describe()
    {
        StringBuilder builder = new StringBuilder();
        builder.append("scope=").append(scope);
        builder.append(", 执行=").append(executedVersions.size());
        if (!executedVersions.isEmpty())
        {
            builder.append(" ").append(executedVersions);
        }
        builder.append(", 跳过=").append(skippedCount);
        if (!blockedVersions.isEmpty())
        {
            builder.append(", 待人工处理=").append(blockedVersions);
        }
        if (isFailed())
        {
            builder.append(", 失败版本=").append(failedVersion).append("：").append(failedError);
        }
        return builder.toString();
    }
}
