package com.iot.common.migration;

import java.util.Date;

/**
 * 一条迁移版本记录（对应 sys_schema_version 一行）。
 */
public class SchemaVersionRecord
{
    /** 版本号 yyyyMMdd_NN，基线记录为配置中的 baseline 版本。 */
    private String version;
    /** master=平台主库，tenant=组织库。 */
    private String scope;
    /** 脚本文件名；基线记录为 &lt;baseline&gt;。 */
    private String script;
    /** 脚本内容 MD5。 */
    private String checksum;
    /** 是否执行成功。 */
    private boolean success;
    /** 失败时的语句序号与错误原因。 */
    private String errorMsg;
    /** 执行耗时，毫秒。 */
    private long durationMs;
    /** 记录写入时间。 */
    private Date executedAt;

    public String getVersion()
    {
        return version;
    }

    public void setVersion(String version)
    {
        this.version = version;
    }

    public String getScope()
    {
        return scope;
    }

    public void setScope(String scope)
    {
        this.scope = scope;
    }

    public String getScript()
    {
        return script;
    }

    public void setScript(String script)
    {
        this.script = script;
    }

    public String getChecksum()
    {
        return checksum;
    }

    public void setChecksum(String checksum)
    {
        this.checksum = checksum;
    }

    public boolean isSuccess()
    {
        return success;
    }

    public void setSuccess(boolean success)
    {
        this.success = success;
    }

    public String getErrorMsg()
    {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg)
    {
        this.errorMsg = errorMsg;
    }

    public long getDurationMs()
    {
        return durationMs;
    }

    public void setDurationMs(long durationMs)
    {
        this.durationMs = durationMs;
    }

    public Date getExecutedAt()
    {
        return executedAt;
    }

    public void setExecutedAt(Date executedAt)
    {
        this.executedAt = executedAt;
    }
}
