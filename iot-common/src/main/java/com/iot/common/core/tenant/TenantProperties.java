package com.iot.common.core.tenant;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 多租户配置，放在 common 供 system 建库与 framework 数据源共同使用。
 */
@Component
@ConfigurationProperties(prefix = "tenant")
public class TenantProperties
{
    private final DataSource datasource = new DataSource();
    private final Redis redis = new Redis();
    private final Init init = new Init();

    public DataSource getDatasource()
    {
        return datasource;
    }

    public Redis getRedis()
    {
        return redis;
    }

    public Init getInit()
    {
        return init;
    }

    public static class DataSource
    {
        private String host = "127.0.0.1";
        private int port = 3306;
        private String username;
        private String password;
        private int maxActive = 10;
        private long maxWait = 3000L;
        private String driverClassName = "com.mysql.cj.jdbc.Driver";
        private String params = "useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull"
                + "&useSSL=true&serverTimezone=GMT%2B8";

        /**
         * 连接/读取超时兜底：主机不可达时尽快失败，避免注册请求与启动期组织库下发长时间挂起。
         * 组织库与主库一般同机房或同宿主，2 秒足够建连；跨公网部署时可在配置里单独调大。
         */
        private int connectTimeout = 2000;
        private int socketTimeout = 30000;

        public String buildUrl(String dbName)
        {
            return "jdbc:mysql://" + host + ":" + port + "/" + dbName + "?" + buildParams();
        }

        public String buildServerUrl()
        {
            return "jdbc:mysql://" + host + ":" + port + "/?" + buildParams();
        }

        /**
         * 组装 JDBC 参数，补齐常用超时与 MySQL8 认证参数。
         * 配置里显式写了就沿用配置，不覆盖。
         */
        public String buildParams()
        {
            StringBuilder builder = new StringBuilder(params == null ? "" : params);
            appendIfAbsent(builder, "connectTimeout", String.valueOf(connectTimeout));
            appendIfAbsent(builder, "socketTimeout", String.valueOf(socketTimeout));
            appendIfAbsent(builder, "allowPublicKeyRetrieval", "true");
            return builder.toString();
        }

        private void appendIfAbsent(StringBuilder builder, String key, String value)
        {
            if (builder.indexOf(key + "=") < 0)
            {
                if (builder.length() > 0 && builder.charAt(builder.length() - 1) != '&')
                {
                    builder.append('&');
                }
                builder.append(key).append('=').append(value);
            }
        }

        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public int getMaxActive() { return maxActive; }
        public void setMaxActive(int maxActive) { this.maxActive = maxActive; }
        public long getMaxWait() { return maxWait; }
        public void setMaxWait(long maxWait) { this.maxWait = maxWait; }
        public String getDriverClassName() { return driverClassName; }
        public void setDriverClassName(String driverClassName) { this.driverClassName = driverClassName; }
        public String getParams() { return params; }
        public void setParams(String params) { this.params = params; }
        public int getConnectTimeout() { return connectTimeout; }
        public void setConnectTimeout(int connectTimeout) { this.connectTimeout = connectTimeout; }
        public int getSocketTimeout() { return socketTimeout; }
        public void setSocketTimeout(int socketTimeout) { this.socketTimeout = socketTimeout; }
    }

    public static class Redis
    {
        /** 灰度开关：关闭时保持原 key，便于分阶段上线。 */
        private boolean enabled = true;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    public static class Init
    {
        /** master：按主库结构克隆（默认）；script：执行 classpath 下的 SQL 脚本。 */
        private String mode = "master";
        private String schema = "sql/tenant/tenant-schema.sql";
        private String data = "sql/tenant/tenant-data.sql";

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public String getSchema() { return schema; }
        public void setSchema(String schema) { this.schema = schema; }
        public String getData() { return data; }
        public void setData(String data) { this.data = data; }
    }
}
