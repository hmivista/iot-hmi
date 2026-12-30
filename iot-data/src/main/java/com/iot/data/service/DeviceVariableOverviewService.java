package com.iot.data.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.iot.common.exception.ServiceException;
import com.iot.data.domain.DeviceVariableOverviewPage;
import com.iot.data.domain.DeviceVariableOverviewRow;
import com.iot.data.domain.IotDeviceRealtime;
import com.iot.device.domain.IotDevice;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.mapper.IotVarTplItemMapper;
import com.iot.device.service.IIotDeviceService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 设备详情「变量概览」分页查询。
 *
 * <p>变量定义按页从模板取（10 条左右），实时值只用当前页的 dataIdentifier
 * 批量查 iot_device_realtime 唯一索引，避免一次返回整台设备 2000+ 条实时数据。</p>
 *
 * @author iot
 */
@Service
public class DeviceVariableOverviewService
{
    /** 单页上限，防止前端传入过大 pageSize 把分页优化绕过去 */
    private static final int MAX_PAGE_SIZE = 200;

    @Resource
    private IotVarTplItemMapper varTplItemMapper;

    @Resource
    private IIotDeviceService iotDeviceService;

    @Resource
    private RealtimeStore realtimeStore;

    /**
     * 分页查询设备变量概览。
     *
     * @param deviceId 设备 ID
     * @param query    变量过滤条件（varGroupId / varType / varName / dataIdentifier）
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 当前页变量 + 实时值 + 总数
     */
    public DeviceVariableOverviewPage selectPage(Long deviceId, IotVarTplItem query, int pageNum, int pageSize)
    {
        if (deviceId == null)
        {
            throw new ServiceException("设备 ID 不能为空");
        }
        IotDevice device = iotDeviceService.selectIotDeviceByDeviceId(deviceId);
        if (device == null)
        {
            throw new ServiceException("设备不存在或已删除");
        }

        int safePageNum = Math.max(1, pageNum);
        int safePageSize = Math.max(1, Math.min(pageSize, MAX_PAGE_SIZE));
        DeviceVariableOverviewPage result = new DeviceVariableOverviewPage();
        result.setPageNum(safePageNum);
        result.setPageSize(safePageSize);

        if (device.getVarTplId() == null)
        {
            result.setRows(Collections.emptyList());
            result.setTotal(0);
            return result;
        }

        IotVarTplItem condition = query == null ? new IotVarTplItem() : query;
        // 模板以设备当前绑定的模板为准，忽略前端传入的 varTplId，避免跨模板取数。
        condition.setVarTplId(device.getVarTplId());

        PageHelper.startPage(safePageNum, safePageSize);
        List<IotVarTplItem> items = varTplItemMapper.selectIotVarTplItemList(condition);
        PageInfo<IotVarTplItem> pageInfo = new PageInfo<>(items);

        result.setTotal(pageInfo.getTotal());
        result.setRows(enrich(deviceId, items));
        return result;
    }

    /**
     * 把变量定义与当前页实时值合并。
     */
    private List<DeviceVariableOverviewRow> enrich(Long deviceId, List<IotVarTplItem> items)
    {
        if (items == null || items.isEmpty())
        {
            return Collections.emptyList();
        }

        Set<String> identifiers = new LinkedHashSet<>();
        for (IotVarTplItem item : items)
        {
            if (item != null && item.getDataIdentifier() != null)
            {
                identifiers.add(item.getDataIdentifier());
            }
        }

        Map<String, IotDeviceRealtime> realtimeMap;
        if (identifiers.isEmpty())
        {
            realtimeMap = Collections.emptyMap();
        }
        else
        {
            List<IotDeviceRealtime> realtimeList =
                    realtimeStore.listByDeviceAndIdentifiers(deviceId, new ArrayList<>(identifiers));
            realtimeMap = realtimeList.stream()
                    .collect(Collectors.toMap(IotDeviceRealtime::getDataIdentifier, Function.identity(), (a, b) -> a));
        }

        List<DeviceVariableOverviewRow> rows = new ArrayList<>(items.size());
        for (IotVarTplItem item : items)
        {
            DeviceVariableOverviewRow row = new DeviceVariableOverviewRow();
            BeanUtils.copyProperties(item, row);
            IotDeviceRealtime realtime = realtimeMap.get(item.getDataIdentifier());
            if (realtime != null)
            {
                row.setCurrentValue(realtime.getCurrentValue());
                row.setQuality(realtime.getQuality());
                row.setRealtimeUpdateTime(realtime.getUpdateTime());
            }
            rows.add(row);
        }
        return rows;
    }
}
