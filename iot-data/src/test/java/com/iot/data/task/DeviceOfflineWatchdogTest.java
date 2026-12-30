package com.iot.data.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.tenant.MainTenant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 巡检判据的单测。
 *
 * <p>只锁纯逻辑：判定点的取值和租户清单的合并规则。落库、锁租户上下文这些要真库，
 * 由现场联调覆盖 —— 但下面这两条一旦错了，会直接导致「设备被误判离线」或
 * 「主库设备永远不巡检」，属于必须钉死的地方。
 */
class DeviceOfflineWatchdogTest
{
    private static final long TIMEOUT_MS = 180_000L;

    @Test
    @DisplayName("判定点 = 最后活跃时刻 + 超时阈值，不是扫描时刻")
    void judgeTimeUsesLastActivePlusTimeout()
    {
        long lastActive = 1_700_000_000_000L;
        long scannedAt = lastActive + 600_000L;   // 晚了 10 分钟才扫到

        Date judged = DeviceOfflineWatchdog.judgeTime(new Date(lastActive), null, null, TIMEOUT_MS, scannedAt);

        assertEquals(lastActive + TIMEOUT_MS, judged.getTime(),
                "离线时间应记录「从这一刻起就认为它没了」，而不是巡检实际跑的时刻");
    }

    @Test
    @DisplayName("判定点必须早于扫描时刻，否则新报文救不回设备")
    void judgeTimeIsEarlierThanScanTime()
    {
        long lastActive = 1_700_000_000_000L;
        long scannedAt = lastActive + 200_000L;

        Date judged = DeviceOfflineWatchdog.judgeTime(new Date(lastActive), null, null, TIMEOUT_MS, scannedAt);

        assertTrue(judged.getTime() < scannedAt,
                "若判定点等于扫描时刻，巡检之后到达的 online 会因为时间不更新而被丢弃");
    }

    @Test
    @DisplayName("没有活跃时间的脏数据用扫描时刻兜底，不能跑到未来去")
    void judgeTimeFallsBackToScanTime()
    {
        long scannedAt = 1_700_000_000_000L;

        Date judged = DeviceOfflineWatchdog.judgeTime(null, null, null, TIMEOUT_MS, scannedAt);

        assertEquals(scannedAt, judged.getTime(),
                "判定点跑到未来会把之后正常的 offline/online 报文全挡掉");
    }

    @Test
    @DisplayName("last_offline_time 比活跃时间更晚的脏数据，判定点要对齐排序键")
    void judgeTimeAlignsWithOrderingFence()
    {
        long lastActive = 1_700_000_000_000L;
        long lastOffline = lastActive + 300_000L;   // 更晚的离线记录
        long scannedAt = lastOffline + 600_000L;

        Date judged = DeviceOfflineWatchdog.judgeTime(
                new Date(lastActive), new Date(lastActive), new Date(lastOffline), TIMEOUT_MS, scannedAt);

        assertEquals(lastOffline, judged.getTime(),
                "判定点早于排序键时 updateOnlineStatusIfNewer 会永远更新 0 行，设备纠正不过来");
    }

    @Test
    @DisplayName("正常场景下判定点仍按活跃时间算，不被排序键带偏")
    void judgeTimeIgnoresOlderFence()
    {
        long lastActive = 1_700_000_000_000L;
        long lastOnline = lastActive;
        long lastOffline = lastActive - 3_600_000L;   // 一小时前的离线记录

        Date judged = DeviceOfflineWatchdog.judgeTime(
                new Date(lastActive), new Date(lastOnline), new Date(lastOffline), TIMEOUT_MS, lastActive);

        assertEquals(lastActive + TIMEOUT_MS, judged.getTime());
    }

    @Test
    @DisplayName("租户清单必须包含主租户 —— 现场用的就是它，漏了等于不巡检")
    void mergeDeptNosAlwaysIncludesMainTenant()
    {
        List<String> deptNos = DeviceOfflineWatchdog.mergeDeptNos(new ArrayList<>());

        assertEquals(1, deptNos.size());
        assertEquals(MainTenant.DEPT_NO, deptNos.get(0));
    }

    @Test
    @DisplayName("租户清单去重，且跳过空编号和 null 元素")
    void mergeDeptNosDedupsAndSkipsBlanks()
    {
        List<SysDept> tenants = Arrays.asList(
                tenant("D340001"),
                tenant(MainTenant.DEPT_NO),   // sys_dept 里出现主租户时不能重复
                tenant("D340001"),            // 重复
                tenant("  "),                 // 空白
                tenant(null),                 // 空编号
                null);                        // null 元素

        List<String> deptNos = DeviceOfflineWatchdog.mergeDeptNos(tenants);

        assertEquals(2, deptNos.size(), "只应剩主租户和一个真实租户");
        assertEquals(MainTenant.DEPT_NO, deptNos.get(0));
        assertEquals("D340001", deptNos.get(1));
    }

    @Test
    @DisplayName("租户列表为 null 时也不能抛，主租户照样巡检")
    void mergeDeptNosHandlesNullList()
    {
        List<String> deptNos = DeviceOfflineWatchdog.mergeDeptNos(null);

        assertEquals(1, deptNos.size());
        assertEquals(MainTenant.DEPT_NO, deptNos.get(0));
    }

    private static SysDept tenant(String deptNo)
    {
        SysDept dept = new SysDept();
        dept.setDeptNo(deptNo);
        return dept;
    }
}