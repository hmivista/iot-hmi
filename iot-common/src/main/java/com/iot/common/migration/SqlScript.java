package com.iot.common.migration;

import java.util.Collections;
import java.util.List;

/**
 * 一个已加载的迁移脚本。
 *
 * <p>不可变值对象：版本号、文件名、内容摘要与切分后的语句在加载阶段一次性确定，
 * 执行阶段只读，避免边执行边解析带来的状态不一致。</p>
 */
public class SqlScript
{
    /** 版本号，格式 yyyyMMdd_NN，字典序即时间序。 */
    private final String version;
    /** 脚本用途描述，取自文件名双下划线之后的部分。 */
    private final String description;
    /** 原始文件名，用于日志与失败定位。 */
    private final String fileName;
    /** 内容 MD5，用于检测已执行脚本是否被改动。 */
    private final String checksum;
    /** 切分后的语句列表。 */
    private final List<String> statements;
    /** 脚本首部是否声明了 -- @archive，声明后允许执行删列/改表等破坏性语句。 */
    private final boolean archiveDeclared;

    public SqlScript(String version, String description, String fileName, String checksum,
            List<String> statements, boolean archiveDeclared)
    {
        this.version = version;
        this.description = description;
        this.fileName = fileName;
        this.checksum = checksum;
        this.statements = Collections.unmodifiableList(statements);
        this.archiveDeclared = archiveDeclared;
    }

    public String getVersion()
    {
        return version;
    }

    public String getDescription()
    {
        return description;
    }

    public String getFileName()
    {
        return fileName;
    }

    public String getChecksum()
    {
        return checksum;
    }

    public List<String> getStatements()
    {
        return statements;
    }

    public boolean isArchiveDeclared()
    {
        return archiveDeclared;
    }

    /** 归档表名使用的紧凑版本号：20261230_01 -> 2026123001。 */
    public String getCompactVersion()
    {
        return version.replace("_", "");
    }

    @Override
    public String toString()
    {
        return version + "(" + description + ")";
    }
}
