package com.iot.tenant.db;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.tenant.TenantProperties;
import com.iot.common.exception.ServiceException;
import com.iot.common.migration.MigrationOptions;
import com.iot.common.migration.MigrationProperties;
import com.iot.common.migration.MigrationResult;
import com.iot.common.migration.SchemaMigrator;
import com.iot.common.migration.SchemaVersionRepository;
import com.iot.common.migration.SqlScript;
import com.iot.common.migration.SqlScriptLoader;
import com.iot.tenant.db.ITenantDbService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.regex.Pattern;

/** 租户数据库初始化。DDL 不放在主库事务内，失败可通过状态重试。 */
@Service
public class TenantDbServiceImpl implements ITenantDbService
{
    private static final Logger log = LoggerFactory.getLogger(TenantDbServiceImpl.class);
    private static final Pattern DB_NAME_PATTERN = Pattern.compile(
            "^(iot_system_db_[0-9]{6}_[0-9]{11}|iot_tenant_[0-9]{4,})$");
    private static final long ORG_ADMIN_ROLE_ID = 100L;

    @Resource
    private TenantProperties tenantProperties;
    @Resource
    private TenantEndpointResolver endpointResolver;
    @Resource
    private TenantSqlScriptExecutor sqlExecutor;
    @Resource
    private TenantSchemaSynchronizer schemaSynchronizer;
    @Resource
    private MigrationProperties migrationProperties;
    @Resource
    private SqlScriptLoader sqlScriptLoader;
    @Resource
    private SchemaMigrator schemaMigrator;
    /** 主库连接只用于读取结构/基础数据，不参与路由。 */
    @Resource(name = "masterDataSource")
    private DataSource masterDataSource;

    /** 保留旧库名能力，仅供历史数据迁移使用。 */
    @Override
    public String generateDbName(Integer dbNum)
    {
        if (dbNum == null || dbNum < 1)
        {
            throw new ServiceException("无效的数据库编号");
        }
        return String.format("iot_tenant_%04d", dbNum);
    }

    @Override
    public boolean createAndInitTenantDb(Integer dbNum)
    {
        String dbName = generateDbName(dbNum);
        validateDbName(dbName);
        try
        {
            createDatabaseIfAbsent(dbName);
            try (Connection connection = open(dbName))
            {
                initializeSchema(connection, dbName);
            }
            log.info("legacy tenant database initialized: dbName={}", dbName);
            return true;
        }
        catch (Exception e)
        {
            log.error("legacy tenant database initialization failed: dbName={}", dbName, e);
            throw asServiceException(e);
        }
    }

    @Override
    public boolean isValidDbName(String dbName)
    {
        return dbName != null && DB_NAME_PATTERN.matcher(dbName).matches();
    }

    @Override
    public void checkConnectivity()
    {
        try (Connection connection = connect(null))
        {
            if (!connection.isValid(3))
            {
                throw new SQLException("连接校验失败（isValid=false）");
            }
        }
        catch (Exception e)
        {
            log.error("tenant database connectivity check failed: endpoint={}", endpointResolver.describe(), e);
            throw new ServiceException("租户数据库不可用：" + describeFailure(e));
        }
    }

    @Override
    public void provisionTenant(SysDept organization, SysUser owner)
    {
        if (organization == null || owner == null || organization.getDeptId() == null || owner.getUserId() == null)
        {
            throw new ServiceException("组织初始化参数不完整");
        }
        String dbName = organization.getDbName();
        validateDbName(dbName);
        try
        {
            createDatabaseIfAbsent(dbName);
            try (Connection connection = open(dbName))
            {
                // 建表/补列属于 DDL，先于业务数据执行；DDL 会自动提交，故不再包进同一事务。
                initializeSchema(connection, dbName);
                connection.setAutoCommit(false);
                try
                {
                    upsertOrganization(connection, organization);
                    upsertOwner(connection, owner);
                    upsertOwnerRole(connection, owner);
                    normalizeRoleDataScope(connection);
                    connection.commit();
                }
                catch (Exception e)
                {
                    connection.rollback();
                    throw e;
                }
                finally
                {
                    connection.setAutoCommit(true);
                }
            }
            log.info("tenant database provisioned: deptNo={}, dbName={}", organization.getDeptNo(), dbName);
        }
        catch (Exception e)
        {
            log.error("tenant database provisioning failed: deptNo={}, dbName={}",
                    organization.getDeptNo(), dbName, e);
            throw asServiceException(e);
        }
    }

    /**
     * 按 tenant.init.mode 选择结构来源。
     *
     * <p>默认 master：以主库为事实来源建表/补列，主库改表后无需再维护 SQL 脚本；
     * script 模式保留给无法读取主库结构（权限受限/离线）的场景。</p>
     */
    private void initializeSchema(Connection tenantConnection, String dbName)
    {
        if (!"master".equalsIgnoreCase(tenantProperties.getInit().getMode()))
        {
            sqlExecutor.execute(tenantConnection, tenantProperties.getInit().getSchema());
            sqlExecutor.execute(tenantConnection, tenantProperties.getInit().getData());
            return;
        }
        try (Connection masterConnection = masterDataSource.getConnection())
        {
            String masterDb = resolveCatalog(masterConnection);
            schemaSynchronizer.sync(masterConnection, masterDb, tenantConnection, dbName);
        }
        catch (SQLException e)
        {
            throw asServiceException(e);
        }
    }

    @Override
    public String syncSchema(String dbName)
    {
        validateDbName(dbName);
        try (Connection masterConnection = masterDataSource.getConnection();
             Connection tenantConnection = open(dbName))
        {
            TenantSchemaSynchronizer.SyncSummary summary = schemaSynchronizer.sync(masterConnection,
                    resolveCatalog(masterConnection), tenantConnection, dbName);
            String message = summary.describe();
            if (!summary.getWarnings().isEmpty())
            {
                message = message + "；" + String.join("；", summary.getWarnings());
            }
            return message;
        }
        catch (Exception e)
        {
            log.error("tenant schema sync failed: dbName={}", dbName, e);
            throw asServiceException(e);
        }
    }

    @Override
    public String applyTenantScripts(String dbName)
    {
        validateDbName(dbName);
        if (!migrationProperties.isEnabled() || !migrationProperties.getTenant().isEnabled())
        {
            return "组织库脚本下发已关闭";
        }
        List<SqlScript> scripts = sqlScriptLoader.load(migrationProperties.getTenant().getLocation());
        try (Connection connection = open(dbName))
        {
            MigrationResult result = schemaMigrator.migrate(connection, SchemaVersionRepository.SCOPE_TENANT,
                    scripts, MigrationOptions.of(migrationProperties), migrationProperties.getBaselineVersion());
            if (result.isChanged())
            {
                log.info("tenant scripts applied: dbName={}, {}", dbName, result.describe());
            }
            return result.describe();
        }
        catch (Exception e)
        {
            log.error("tenant scripts apply failed: dbName={}", dbName, e);
            throw asServiceException(e);
        }
    }

    private String resolveCatalog(Connection connection) throws SQLException
    {
        String catalog = connection.getCatalog();
        if (catalog == null || catalog.isEmpty())
        {
            throw new ServiceException("无法识别主库名称，请确认主数据源 URL 已指定库名");
        }
        return catalog;
    }

    private void createDatabaseIfAbsent(String dbName) throws Exception
    {
        try (Connection connection = connect(null);
             Statement statement = connection.createStatement())
        {
            // dbName 已通过白名单正则校验，不接受客户端直接传入。
            statement.execute("CREATE DATABASE IF NOT EXISTS `" + dbName
                    + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
    }

    private Connection open(String dbName) throws Exception
    {
        return connect(dbName);
    }

    /**
     * 建连统一入口：主机不可达时自动回退主库地址并重试一次，避免配置写死 docker 服务名导致注册失败。
     */
    private Connection connect(String dbName) throws Exception
    {
        TenantProperties.DataSource properties = tenantProperties.getDatasource();
        String url = dbName == null ? endpointResolver.buildServerUrl() : endpointResolver.buildUrl(dbName);
        try
        {
            return DriverManager.getConnection(url, properties.getUsername(), properties.getPassword());
        }
        catch (Exception e)
        {
            if (isHostResolutionFailure(e) && endpointResolver.fallbackToMaster(e))
            {
                String fallbackUrl = dbName == null ? endpointResolver.buildServerUrl()
                        : endpointResolver.buildUrl(dbName);
                return DriverManager.getConnection(fallbackUrl, properties.getUsername(), properties.getPassword());
            }
            throw e;
        }
    }

    private void upsertOrganization(Connection connection, SysDept organization) throws Exception
    {
        String sql = "insert into sys_dept(dept_id,parent_id,ancestors,dept_name,order_num,leader,phone,email,"
                + "status,del_flag,tenant_flag,dept_no,region_code,region_name,contact_phone,db_name,db_num,"
                + "db_status,member_count,create_by,create_time) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) "
                + "on duplicate key update dept_name=values(dept_name),leader=values(leader),phone=values(phone),"
                + "email=values(email),tenant_flag='1',dept_no=values(dept_no),region_code=values(region_code),"
                + "region_name=values(region_name),contact_phone=values(contact_phone),db_name=values(db_name),"
                + "db_num=values(db_num),db_status='1',update_time=sysdate()";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            int i = 1;
            ps.setLong(i++, organization.getDeptId());
            ps.setLong(i++, 0L);
            ps.setString(i++, "0");
            ps.setString(i++, organization.getDeptName());
            ps.setInt(i++, organization.getOrderNum() == null ? 100 : organization.getOrderNum());
            ps.setString(i++, organization.getLeader());
            ps.setString(i++, organization.getPhone());
            ps.setString(i++, organization.getEmail());
            ps.setString(i++, "0");
            ps.setString(i++, "0");
            ps.setString(i++, "1");
            ps.setString(i++, organization.getDeptNo());
            ps.setString(i++, organization.getRegionCode());
            ps.setString(i++, organization.getRegionName());
            ps.setString(i++, organization.getContactPhone());
            ps.setString(i++, organization.getDbName());
            ps.setInt(i++, organization.getDbNum());
            ps.setString(i++, "1");
            ps.setInt(i++, organization.getMemberCount() == null ? 1 : organization.getMemberCount());
            ps.setString(i++, organization.getCreateBy());
            ps.setTimestamp(i, new Timestamp(organization.getCreateTime().getTime()));
            ps.executeUpdate();
        }
    }

    private void upsertOwner(Connection connection, SysUser owner) throws Exception
    {
        String sql = "insert into sys_user(user_id,dept_id,user_name,nick_name,email,phonenumber,password,status,"
                + "del_flag,db_num,dept_no,db_name,is_owner,create_by,create_time) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) "
                + "on duplicate key update dept_id=values(dept_id),user_name=values(user_name),nick_name=values(nick_name),"
                + "email=values(email),phonenumber=values(phonenumber),status='0',del_flag='0',"
                + "dept_no=values(dept_no),db_name=values(db_name),is_owner='1',update_time=sysdate()";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            int i = 1;
            ps.setLong(i++, owner.getUserId());
            ps.setLong(i++, owner.getDeptId());
            ps.setString(i++, owner.getUserName());
            ps.setString(i++, owner.getNickName());
            ps.setString(i++, owner.getEmail());
            ps.setString(i++, owner.getPhonenumber());
            ps.setString(i++, owner.getPassword());
            ps.setString(i++, "0");
            ps.setString(i++, "0");
            ps.setObject(i++, owner.getDbNum());
            ps.setString(i++, owner.getDeptNo());
            ps.setString(i++, owner.getDbName());
            ps.setString(i++, "1");
            ps.setString(i++, owner.getCreateBy());
            ps.setTimestamp(i, new Timestamp(owner.getCreateTime().getTime()));
            ps.executeUpdate();
        }
    }

    private void upsertOwnerRole(Connection connection, SysUser owner) throws Exception
    {
        String roleSql = "insert into sys_role(role_id,role_name,role_key,role_sort,data_scope,status,del_flag,create_by,create_time) "
                + "values(?,?,?,?,?,'0','0',?,sysdate()) on duplicate key update role_name=values(role_name),"
                + "role_key=values(role_key),status='0',del_flag='0'";
        try (PreparedStatement ps = connection.prepareStatement(roleSql))
        {
            ps.setLong(1, ORG_ADMIN_ROLE_ID);
            ps.setString(2, "组织管理员");
            ps.setString(3, "org_admin");
            ps.setInt(4, 1);
            ps.setString(5, "1");
            ps.setString(6, owner.getUserName());
            ps.executeUpdate();
        }
        // 菜单只来自 tenant-data 白名单；角色权限随菜单升级可幂等补齐。
        try (Statement statement = connection.createStatement())
        {
            statement.executeUpdate("insert ignore into sys_role_menu(role_id,menu_id) "
                    + "select " + ORG_ADMIN_ROLE_ID + ",menu_id from sys_menu");
            statement.executeUpdate("insert ignore into sys_user_role(user_id,role_id) values("
                    + owner.getUserId() + "," + ORG_ADMIN_ROLE_ID + ")");
        }
    }

    /**
     * 组织库物理隔离，角色数据范围统一为「全部数据」。
     * 模板里的自定义范围依赖 sys_role_dept，复制到组织库后没有对应组织授权，
     * 会让组织/用户/角色列表被拼成 dept_id in (空) 而全部为空。
     */
    private void normalizeRoleDataScope(Connection connection) throws Exception
    {
        try (Statement statement = connection.createStatement())
        {
            statement.executeUpdate("update sys_role set data_scope='1' where data_scope is null or data_scope<>'1'");
        }
    }

    private void validateDbName(String dbName)
    {
        if (dbName == null || !DB_NAME_PATTERN.matcher(dbName).matches())
        {
            throw new ServiceException("非法租户数据库名");
        }
    }

    private ServiceException asServiceException(Exception e)
    {
        if (e instanceof ServiceException)
        {
            return (ServiceException) e;
        }
        // 调用方（provisionTenant / SysRegisterService）已经记录了完整堆栈，这里只做错误翻译，避免同一异常刷三遍日志。
        return new ServiceException("租户数据库初始化失败：" + describeFailure(e));
    }

    /**
     * 只有「主机名解析失败」才自动改用主库地址重试。
     * 端口不通/超时可能是独立数据库实例临时故障，悄悄改写到主库会把租户库建到错误实例上。
     */
    private boolean isHostResolutionFailure(Throwable error)
    {
        Throwable current = error;
        while (current != null)
        {
            if (current instanceof UnknownHostException)
            {
                return true;
            }
            if (current.getCause() == current)
            {
                break;
            }
            current = current.getCause();
        }
        return false;
    }

    /** 把驱动异常翻译成运维能直接定位的说明，写入 init_error 与日志。 */
    private String describeFailure(Throwable error)
    {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root)
        {
            root = root.getCause();
        }
        String endpoint = endpointResolver.describe();
        if (root instanceof UnknownHostException)
        {
            return "租户库主机名无法解析（" + endpoint + "），请检查 tenant.datasource.host 或容器网络";
        }
        if (root instanceof ConnectException || root instanceof java.net.NoRouteToHostException)
        {
            return "无法连接租户库 " + endpoint + "，请确认 MySQL 已启动且端口可访问";
        }
        if (root instanceof java.net.SocketTimeoutException)
        {
            return "连接租户库 " + endpoint + " 超时，请检查网络与防火墙";
        }
        if (error instanceof SQLException)
        {
            SQLException sqlException = (SQLException) error;
            switch (sqlException.getErrorCode())
            {
                case 1045:
                    return "租户库账号或密码错误（" + endpoint + "）";
                case 1044:
                    return "租户库账号无建库或访问权限（" + endpoint + "）";
                case 1049:
                    return "租户数据库不存在（" + endpoint + "）";
                default:
                    break;
            }
        }
        String message = root.getMessage();
        if (message == null || message.isEmpty())
        {
            message = root.getClass().getSimpleName();
        }
        return message.length() > 200 ? message.substring(0, 200) : message;
    }
}
