package com.iot.tenant.datasource;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.tenant.MainTenant;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.service.ITenantService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** deptNo 到租户库的短 TTL 缓存，组织状态变更时必须 evict。 */
@Component
public class TenantDeptResolver
{
    private static final long TTL_NANOS = TimeUnit.MINUTES.toNanos(5);
    private static final Pattern DEPT_NO = Pattern.compile("^[A-Z0-9_-]{2,32}$");

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @Resource
    private ITenantService tenantService;

    @Resource
    private TenantDataSourceRegistry tenantDataSourceRegistry;

    public TenantRoute resolve(String deptNo)
    {
        if (StringUtils.isEmpty(deptNo) || !DEPT_NO.matcher(deptNo).matches())
        {
            throw new ServiceException("组织编号格式不正确");
        }
        // 主租户：不查 sys_dept、不建租户库，数据统一落主库。
        if (MainTenant.isMain(deptNo))
        {
            String masterDbName = tenantDataSourceRegistry.getMasterDbName();
            if (StringUtils.isEmpty(masterDbName))
            {
                throw new ServiceException("主库未就绪，无法路由主租户业务");
            }
            return new TenantRoute(null, deptNo, masterDbName);
        }
        CacheEntry cached = cache.get(deptNo);
        long now = System.nanoTime();
        if (cached != null && now - cached.loadedAtNanos < TTL_NANOS)
        {
            return cached.route;
        }
        synchronized (cache)
        {
            cached = cache.get(deptNo);
            if (cached != null && now - cached.loadedAtNanos < TTL_NANOS)
            {
                return cached.route;
            }
            String previousDeptNo = TenantContext.getDeptNo();
            String previousDbName = TenantContext.getDbName();
            TenantContext.clear();
            try
            {
                SysDept organization = tenantService.selectEnabledTenant(deptNo);
                TenantRoute route = new TenantRoute(organization.getDeptId(), organization.getDeptNo(),
                        organization.getDbName());
                cache.put(deptNo, new CacheEntry(route, System.nanoTime()));
                return route;
            }
            finally
            {
                if (previousDbName != null)
                {
                    TenantContext.set(previousDeptNo, previousDbName);
                }
                else
                {
                    TenantContext.clear();
                }
            }
        }
    }

    public void evict(String deptNo)
    {
        if (deptNo != null)
        {
            cache.remove(deptNo);
        }
    }

    public static class TenantRoute
    {
        private final Long deptId;
        private final String deptNo;
        private final String dbName;

        public TenantRoute(Long deptId, String deptNo, String dbName)
        {
            this.deptId = deptId;
            this.deptNo = deptNo;
            this.dbName = dbName;
        }

        public Long getDeptId() { return deptId; }
        public String getDeptNo() { return deptNo; }
        public String getDbName() { return dbName; }
    }

    private static class CacheEntry
    {
        private final TenantRoute route;
        private final long loadedAtNanos;

        private CacheEntry(TenantRoute route, long loadedAtNanos)
        {
            this.route = route;
            this.loadedAtNanos = loadedAtNanos;
        }
    }
}
