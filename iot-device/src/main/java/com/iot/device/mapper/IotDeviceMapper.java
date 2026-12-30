package com.iot.device.mapper;

import com.iot.device.domain.IotDevice;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 设备Mapper接口
 *
 * @author codex
 * @date 2026-05-22
 */
public interface IotDeviceMapper
{
    public IotDevice selectIotDeviceByDeviceId(Long deviceId);

    public IotDevice selectIotDeviceByDeviceNo(@Param("deviceNo") String deviceNo);

    public String selectMaxDeviceNo(String prefix);

    public List<IotDevice> selectIotDeviceList(IotDevice iotDevice);

    public int insertIotDevice(IotDevice iotDevice);

    public int updateIotDevice(IotDevice iotDevice);

    /**
     * 仅当事件时间不早于当前最后状态时间时更新，避免乱序 MQTT 消息回滚设备状态。
     */
    public int updateOnlineStatusIfNewer(@Param("deviceId") Long deviceId,
                                         @Param("onlineStatus") String onlineStatus,
                                         @Param("eventTime") Date eventTime);

    /**
     * 查出「状态仍是在线、但最后活跃时间早于 deadline」的设备。
     *
     * <p>给在线状态巡检用。判据是 {@code last_active_time}（心跳/数据/状态报文都会推进它）：
     * <ul>
     *   <li>不能用 {@code last_online_time} —— 它参与状态报文的时间戳排序，语义不同；</li>
     *   <li>不能用 {@code update_time} —— 改排序、改名称这类无关操作都会刷新它。</li>
     * </ul>
     *
     * <p>{@code last_active_time} 为 null 但状态在线属于脏数据（或升级前遗留），一并返回判离线。
     */
    public List<IotDevice> selectStaleOnlineDevices(@Param("deadline") Date deadline);

    /**
     * 只推进「最后活跃时间」，不动在线状态。
     *
     * <p>心跳专用。为什么不能复用 {@link #updateOnlineStatusIfNewer}：
     * <ul>
     *   <li>心跳把 {@code online_status} 置 1 会让 PLC 断线的 offline 又被心跳顶回在线，
     *       变成「平台显示在线、数据不更新」的假在线；</li>
     *   <li>心跳把 {@code last_online_time} 推到未来会破坏状态报文的乱序保护 ——
     *       之后正常到达的 offline 报文时间更早，会被当过期丢弃。</li>
     * </ul>
     *
     * <p>用 {@code greatest} 保证时间只前进不后退，乱序心跳不会回滚活跃时间。
     */
    public int touchActiveTime(@Param("deviceId") Long deviceId,
                               @Param("activeAt") Date activeAt);

    public int deleteIotDeviceByDeviceId(Long deviceId);

    public int deleteIotDeviceByDeviceIds(Long[] deviceIds);

    public int updateIotDeviceSort(IotDevice iotDevice);

}
