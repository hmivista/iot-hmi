package com.iot.tenant.db;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.migration.MigrationLock;
import com.iot.common.migration.MigrationProperties;
import com.iot.common.migration.SchemaFingerprint;
import com.iot.common.migration.SqlScript;
import com.iot.common.migration.SqlScriptLoader;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.service.ITenantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 组织库批量下发：主库升级完成后，把所有组织库补齐到同一结构并执行组织库脚本。
 *
 * <p>放在应用就绪事件之后异步执行，不拉长启动时间，也不占用请求线程。
 * 每次启动先比对"主库结构指纹 + 组织库脚本摘要"，与上次一致则整体跳过，
 * 避免每次重启都全量扫描所有组织库。</p>
 *
 * <p>单个组织库失败只记日志，不影响其他组织库，也不阻塞服务对外可用；
 * 失败的库不会写入指纹，下次启动会自动重试，也可在后台手工点"一键同步"。</p>
 *
 * <p>并发度由 migration.tenant.concurrency 控制：默认 1 为串行，最稳；
 * 组织库较多时可调到 2~4 缩短耗时，上限 8，避免同时打开过多连接把主库连接池占满。
 * 不同组织库是不同 schema，DDL 之间没有元数据锁竞争，并发本身是安全的。</p>
 */
@Component
public class TenantSchemaBootstrap
{
    private static final Logger log = LoggerFactory.getLogger(TenantSchemaBootstrap.class);

    /** 并发度上限：每路下发占用主库 + 组织库各一个连接，过高会挤占主库业务连接池。 */
    private static final int MAX_CONCURRENCY = 8;

    /** 主库连接只用于读取结构指纹与加锁。 */
    @Resource(name = "masterDataSource")
    private DataSource masterDataSource;

    @Resource
    private ITenantService tenantService;

    @Resource
    private ITenantDbService tenantDbService;

    @Resource
    private MigrationProperties migrationProperties;

    @Resource
    private SqlScriptLoader sqlScriptLoader;

    @Resource
    private SchemaFingerprint schemaFingerprint;

    /** 编排线程：等待应用就绪后启动一轮下发，本身不做同步，串行模式下直接复用。 */
    private final ExecutorService dispatcher = Executors.newSingleThreadExecutor(new NamedThreadFactory("tenant-schema-bootstrap"));

    /** 并发下发时的临时线程池，仅在本轮内存在，停机时用于中断；串行模式为空。 */
    private volatile ExecutorService workers;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady()
    {
        if (!migrationProperties.isEnabled())
        {
            log.info("[schema-migration] 组织库下发已关闭（migration.enabled=false）");
            return;
        }
        if (!migrationProperties.getTenant().isEnabled())
        {
            log.info("[schema-migration] 组织库下发已关闭（migration.tenant.enabled=false），可后台手工同步");
            return;
        }
        dispatcher.execute(new Runnable()
        {
            @Override
            public void run()
            {
                try
                {
                    bootstrap();
                }
                catch (Exception e)
                {
                    // 后台任务失败不影响主服务，只留日志待下次启动重试。
                    log.error("[schema-migration] 组织库批量下发异常终止", e);
                }
            }
        });
    }

    @PreDestroy
    public void shutdown()
    {
        ExecutorService pool = workers;
        if (pool != null)
        {
            pool.shutdownNow();
        }
        dispatcher.shutdownNow();
    }

    private void bootstrap() throws Exception
    {
        long start = System.currentTimeMillis();
        MigrationLock lock = new MigrationLock();
        try (Connection masterConnection = masterDataSource.getConnection())
        {
            int timeout = migrationProperties.getLockTimeoutSeconds();
            if (!lock.tryLock(masterConnection, MigrationLock.TENANT_LOCK, timeout))
            {
                log.warn("[schema-migration] 未获取到组织库下发锁，可能有其他实例正在同步，本次跳过");
                return;
            }
            try
            {
                String current = currentSignature(masterConnection);
                String stored = schemaFingerprint.readStored(masterConnection);
                if (current != null && current.equals(stored))
                {
                    log.info("[schema-migration] 主库结构与组织库脚本均未变化，跳过组织库下发");
                    return;
                }
                List<SysDept> targets = selectTargets();
                DispatchResult result = dispatch(targets);
                long cost = System.currentTimeMillis() - start;
                log.info("[schema-migration] 组织库下发结束：共 {} 个，成功 {}，失败 {}，耗时 {} ms",
                        targets.size(), result.getSuccess(), result.getFailed(), cost);
                if (result.getFailed() <= migrationProperties.getTenant().getMaxFailures() && current != null)
                {
                    schemaFingerprint.store(masterConnection, current);
                }
                else if (result.getFailed() > 0)
                {
                    log.warn("[schema-migration] 有 {} 个组织库下发失败，本次不记录指纹，下次启动自动重试", result.getFailed());
                }
            }
            finally
            {
                lock.unlock(masterConnection, MigrationLock.TENANT_LOCK);
            }
        }
    }

    /** 只保留已分配库名的组织，其余尚未开通库的组织跳过。 */
    private List<SysDept> selectTargets()
    {
        List<SysDept> organizations = tenantService.selectTenantList(new SysDept());
        List<SysDept> targets = new ArrayList<>(organizations.size());
        for (SysDept organization : organizations)
        {
            if (organization != null && !StringUtils.isEmpty(organization.getDbName()))
            {
                targets.add(organization);
            }
        }
        return targets;
    }

    /** 按配置的并发度下发，串行与并发共用同一套单库逻辑，失败互相隔离。 */
    private DispatchResult dispatch(List<SysDept> targets) throws InterruptedException
    {
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        int total = targets.size();
        int concurrency = resolveConcurrency();
        if (concurrency <= 1 || total <= 1)
        {
            for (int i = 0; i < total; i++)
            {
                syncOne(targets.get(i), i + 1, total, success, failed);
            }
            return new DispatchResult(success.get(), failed.get());
        }
        log.info("[schema-migration] 组织库下发并发度：{}", concurrency);
        ExecutorService pool = Executors.newFixedThreadPool(concurrency, new NamedThreadFactory("tenant-schema-worker"));
        workers = pool;
        try
        {
            List<Future<?>> futures = new ArrayList<>(total);
            for (int i = 0; i < total; i++)
            {
                final SysDept target = targets.get(i);
                final int index = i + 1;
                futures.add(pool.submit(new Runnable()
                {
                    @Override
                    public void run()
                    {
                        syncOne(target, index, total, success, failed);
                    }
                }));
            }
            awaitAll(futures);
            return new DispatchResult(success.get(), failed.get());
        }
        finally
        {
            pool.shutdown();
            workers = null;
        }
    }

    /** 单库内部已捕获业务异常，这里只兜底线程级异常，避免一个库把整轮拖死。 */
    private void awaitAll(List<Future<?>> futures) throws InterruptedException
    {
        for (Future<?> future : futures)
        {
            try
            {
                future.get();
            }
            catch (ExecutionException e)
            {
                log.error("[schema-migration] 组织库下发线程异常", e.getCause());
            }
        }
    }

    /**
     * 单个组织库下发：结构按主库克隆（建缺表、补缺列、补缺索引、复制基础数据），
     * 再执行组织库自有脚本（改列类型、数据订正等主库克隆覆盖不到的部分）。
     */
    private void syncOne(SysDept organization, int index, int total, AtomicInteger success, AtomicInteger failed)
    {
        String dbName = organization.getDbName();
        long start = System.currentTimeMillis();
        log.info("[schema-migration] 组织库下发开始（{}/{}）：deptNo={}, dbName={}",
                index, total, organization.getDeptNo(), dbName);
        try
        {
            tenantDbService.syncSchema(dbName);
            tenantDbService.applyTenantScripts(dbName);
            success.incrementAndGet();
            log.info("[schema-migration] 组织库下发完成（{}/{}）：dbName={}，耗时 {} ms",
                    index, total, dbName, System.currentTimeMillis() - start);
        }
        catch (Exception e)
        {
            failed.incrementAndGet();
            log.error("[schema-migration] 组织库下发失败：deptNo={}, dbName={}，{}",
                    organization.getDeptNo(), dbName, e.getMessage(), e);
        }
    }

    /** 配置值裁剪到 1~MAX_CONCURRENCY，误配成很大也不会打满连接池。 */
    private int resolveConcurrency()
    {
        int configured = migrationProperties.getTenant().getConcurrency();
        if (configured <= 1)
        {
            return 1;
        }
        if (configured > MAX_CONCURRENCY)
        {
            log.warn("[schema-migration] 配置的并发度 {} 超过上限，按 {} 执行", configured, MAX_CONCURRENCY);
            return MAX_CONCURRENCY;
        }
        return configured;
    }

    /**
     * 本次下发的目标签名：主库结构指纹 + 组织库脚本版本与内容摘要。
     *
     * <p>只改代码不涉及结构时签名不变，启动就不会扫描任何组织库。</p>
     */
    private String currentSignature(Connection masterConnection) throws Exception
    {
        String structure = schemaFingerprint.compute(masterConnection);
        List<SqlScript> scripts = sqlScriptLoader.load(migrationProperties.getTenant().getLocation());
        StringBuilder builder = new StringBuilder(structure == null ? "" : structure);
        for (SqlScript script : scripts)
        {
            builder.append('|').append(script.getVersion()).append(':').append(script.getChecksum());
        }
        return SchemaFingerprint.digest(builder.toString());
    }

    /** 本轮结果统计。 */
    private static class DispatchResult
    {
        private final int success;
        private final int failed;

        DispatchResult(int success, int failed)
        {
            this.success = success;
            this.failed = failed;
        }

        int getSuccess()
        {
            return success;
        }

        int getFailed()
        {
            return failed;
        }
    }

    /** 守护线程工厂，线程名便于在日志里区分编排线程与并发工作线程。 */
    private static class NamedThreadFactory implements ThreadFactory
    {
        private final String prefix;
        private final AtomicInteger counter = new AtomicInteger(1);

        NamedThreadFactory(String prefix)
        {
            this.prefix = prefix;
        }

        @Override
        public Thread newThread(Runnable runnable)
        {
            Thread thread = new Thread(runnable, prefix + "-" + counter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        }
    }
}
