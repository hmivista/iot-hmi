package com.iot.tenant.db;

import com.iot.common.exception.ServiceException;
import com.iot.common.migration.SqlScriptSplitter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * 执行不含存储过程的租户初始化脚本（tenant.init.mode=script 时使用）。
 *
 * <p>语句切分复用 {@link SqlScriptSplitter}，与主库迁移器保持同一套解析规则；
 * 本类对"对象已存在""数据已存在"错误保持宽松，用于可重复执行的初始化脚本。
 * 版本化迁移请走 {@code SchemaMigrator}，那条路径不允许吞任何错误。</p>
 */
@Component
public class TenantSqlScriptExecutor
{
    private static final Logger log = LoggerFactory.getLogger(TenantSqlScriptExecutor.class);

    public void execute(Connection connection, String classpath)
    {
        String script = read(classpath);
        List<String> statements = SqlScriptSplitter.split(script);
        int index = 0;
        for (String sql : statements)
        {
            index++;
            try (Statement statement = connection.createStatement())
            {
                statement.execute(sql);
            }
            catch (SQLException e)
            {
                // 幂等重试允许对象已存在；其他错误必须中止初始化。
                if (e.getErrorCode() == 1050 || e.getErrorCode() == 1060 || e.getErrorCode() == 1061)
                {
                    continue;
                }
                // 基础数据允许重复执行，但不能吞掉其他约束错误。
                if (e.getErrorCode() == 1062)
                {
                    continue;
                }
                String preview = sql.length() > 160 ? sql.substring(0, 160) : sql;
                log.error("tenant sql failed: script={}, statement={}, sql={}", classpath, index, preview, e);
                throw new ServiceException("租户脚本执行失败：" + e.getMessage());
            }
        }
    }

    private String read(String classpath)
    {
        try
        {
            ClassPathResource resource = new ClassPathResource(classpath);
            if (!resource.exists())
            {
                throw new ServiceException("租户初始化脚本不存在：" + classpath);
            }
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new ServiceException("读取租户初始化脚本失败：" + e.getMessage());
        }
    }

}
