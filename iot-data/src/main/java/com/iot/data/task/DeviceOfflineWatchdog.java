package com.iot.data.task;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.tenant.MainTenant;
import com.iot.common.core.tenant.TenantContext;
import com.iot.data.service.DevicePresenceDispatcher;
import com.iot.device.domain.IotDevice;
import com.iot.device.mapper.IotDeviceMapper;
import com.iot.tenant.datasource.TenantDeptResolver;
import com.iot.tenant.service.ITenantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 设备在线状态巡检：兜住「连接还在、但永远不再发消息」的僵尸设备。
 *
 * <h3>为什么需要它</h3>
 * <p>采集器侧已经做了三件事来保证离线能被报上来：S7 掉线主动上报、MQTT 遗嘱、正常退出发 offline。
 * 但它们有个共同前提 —— <b>进程还能发出报文</b>。如果进程活着、线程全卡死（数据库死锁、
 * 驱动 native 调用挂住、磁盘写满导致日志阻塞），MQTT 连接可能还挂在 broker 上，
 * 心跳由 Paho 内部线程维持，遗嘱永远不会触发。结果就是平台一直显示在线，
 * 而数据停在最后一个值 —— 这是最危险的一种「假在线」。
 *
 * <p>巡检从相反方向判定：<b>不管你为什么没消息，只要超过阈值没消息就判离线</b>。
 *
 * <h3>判据为什么是 last_active_time</h3>
 * <p>采集器会按固定间隔发心跳（{@code up/status} + {@code heartbeat=true}），
 * 平台收到后只推进 {@code last_active_time}，所以这个字段就是「最后一次证明自己活着的时刻」。
 *
 * <p><b>不能用 {@code last_online_time}。</b>那个字段参与状态报文的乱序保护
 * （{@code eventTime >= greatest(last_online_time, last_offline_time)}），
 * 被心跳推到未来之后，正常到达的 offline 报文会因为「时间更早」被判过期而丢弃 ——
 * PLC 断电反而报不上来。两个语义必须用两个字段。
 *
 * <p>也不能用 {@code update_time}：改设备名、调排序、改地址都会刷新它，
 * 用它判活会把卡死的设备判成在线，正是要解决的问题。
 *
 * <h3>为什么跨租户遍历</h3>
 * <p>设备表在每个租户自己的库里，没有跨库视图。巡检必须逐个租户切上下文扫一遍。
 * 只扫 {@code online_status='1'} 的设备，且只取判离线需要的几个字段，
 * 单次开销随「在线设备数」增长而不是「设备总数」，几十台的量级可以忽略。
 *
 * @author iot
 */
@Component
public class DeviceOfflineWatchdog
{
    private static final Logger log = LoggerFactory.getLogger(DeviceOfflineWatchdog.class);

    /** 写进在线状态流水的原因，用来和设备自己上报的 offline 区分 */
    public static final String REASON_WATCHDOG = "platform:watchdog";

    @Resource
    private ITenantService tenantService;

    @Resource
    private TenantDeptResolver tenantDeptResolver;

    @Resource
    private IotDeviceMapper deviceMapper;

    @Resource
    private DevicePresenceDispatcher presenceDispatcher;

    /**
     * 多久没有心跳就判离线。
     *
     * <p>默认 180 秒 = 采集器心跳间隔（60 秒）的 3 倍，容忍连续丢两次心跳。
     * 调小会让弱网现场频繁误判，调大则设备真挂时发现更慢。
     */
    @Value("${device.watchdog.timeout-ms:180000}")
    private long timeoutMs;

    /**
     * 巡检入口。
     *
     * <p>{@code fixedDelay} 而不是 {@code fixedRate}：一轮扫完 30 秒后再开始下一轮，
     * 租户多的时候不会因为上一轮没跑完就叠上来。
     *
     * <p>首次延迟 90 秒，避开启动时租户库和 MQTT 都还没就绪的窗口。
     */
    @Scheduled(fixedDelayString = "${device.watchdog.interval-ms:30000}",
            initialDelayString = "${device.watchdog.initial-delay-ms:90000}")
    public void sweep()
    {
        long startedAt = System.currentTimeMillis();
        Date deadline = new Date(startedAt - timeoutMs);

        int marked = 0;
        for (String deptNo : collectTenantDeptNos())
        {
            try
            {
                marked += sweepTenant(deptNo, deadline);
            }
            catch (Exception e)
            {
                // 单个租户库不可用不能拖垮其他租户的巡检
                log.warn("offline watchdog skipped tenant {}: {}", deptNo, e.getMessage());
            }
        }
        if (marked > 0)
        {
            log.warn("offline watchdog marked {} device(s) offline in {}ms (timeout={}ms)",
                    marked, System.currentTimeMillis() - startedAt, timeoutMs);
        }
        else
        {
            log.debug("offline watchdog done in {}ms, nothing stale",
                    System.currentTimeMillis() - startedAt);
        }
    }

    /**
     * 扫一个租户库。
     *
     * @return 本轮判离线的设备数
     */
    private int sweepTenant(String deptNo, Date deadline)
    {
        TenantDeptResolver.TenantRoute route = tenantDeptResolver.resolve(deptNo);
        TenantContext.set(route.getDeptNo(), route.getDbName());
        try
        {
            List<IotDevice> stale = deviceMapper.selectStaleOnlineDevices(deadline);
            if (stale == null || stale.isEmpty())
            {
                return 0;
            }
            int marked = 0;
            for (IotDevice device : stale)
            {
                Date judgedAt = judgeTime(device);
                if (presenceDispatcher.markOfflineByWatchdog(device, judgedAt, REASON_WATCHDOG))
                {
                    marked++;
                }
            }
            return marked;
        }
        finally
        {
            TenantContext.clear();
        }
    }

    /**
     * 判定点 = 「最后活跃时刻 + 超时阈值」，但不得早于状态排序键。
     *
     * <p>主语义：设备 10:00 断的、巡检 10:05 才扫到，流水里离线时间应该是 10:03 而不是 10:05
     * —— 后者会让「离线了多久」这类统计凭空多出两分钟。这同时保证了并发安全：
     * 巡检之后到达的新 online 报文时间一定更大，能正确把设备救回在线。
     *
     * <p>兜底语义：{@code updateOnlineStatusIfNewer} 的条件是
     * {@code eventTime >= greatest(last_online_time, last_offline_time)}。
     * 如果库里存在「状态在线、但 last_offline_time 比 last_online_time 更晚」的脏数据，
     * 纯按「活跃时间 + 阈值」算出来的判定点会小于这个门槛，更新永远失败、设备永远纠正不过来。
     * 所以判定点还要取一次 {@code max}，与排序键对齐（SQL 用的是 {@code >=}，相等即可通过）。
     * 顺带避免把 last_offline_time 写成一个更早的时间造成倒退。
     *
     * <p>包内可见，便于单测直接锁定这段语义。
     */
    static Date judgeTime(Date lastActive, Date lastOnline, Date lastOffline, long timeoutMs, long now)
    {
        // 没有任何活跃记录却是在线态（脏数据或升级前遗留）：以扫描时刻为基准，
        // 保证至少能把它纠正成离线，不会一直卡在在线。注意不能再加超时阈值，
        // 否则判定点会跑到未来，反而把之后正常的 offline/online 报文全挡掉。
        long base = lastActive == null ? now : lastActive.getTime() + timeoutMs;
        long fence = Math.max(lastOnline == null ? 0L : lastOnline.getTime(),
                lastOffline == null ? 0L : lastOffline.getTime());
        return new Date(Math.max(base, fence));
    }

    private Date judgeTime(IotDevice device)
    {
        return judgeTime(device.getLastActiveTime(), device.getLastOnlineTime(),
                device.getLastOfflineTime(), timeoutMs, System.currentTimeMillis());
    }

    /**
     * 收集所有需要巡检的租户编号：主租户 + 所有租户库。
     *
     * <p>主租户不走 {@code sys_dept}（见 {@link MainTenant}），必须手动带上，
     * 否则主库里的设备永远不会被巡检 —— 而现场恰恰用的就是主租户。
     *
     * <p>包内可见，便于单测验证「主租户不会漏、重复不会重」。
     */
    static List<String> mergeDeptNos(List<SysDept> tenants)
    {
        List<String> deptNos = new ArrayList<>();
        deptNos.add(MainTenant.DEPT_NO);
        if (tenants == null)
        {
            return deptNos;
        }
        for (SysDept tenant : tenants)
        {
            String deptNo = tenant == null ? null : tenant.getDeptNo();
            if (deptNo != null && !deptNo.trim().isEmpty() && !deptNos.contains(deptNo))
            {
                deptNos.add(deptNo);
            }
        }
        return deptNos;
    }

    private List<String> collectTenantDeptNos()
    {
        // 主库控制面查询，不需要（也不应该有）租户上下文
        TenantContext.clear();
        return mergeDeptNos(tenantService.selectTenantList(new SysDept()));
    }
}