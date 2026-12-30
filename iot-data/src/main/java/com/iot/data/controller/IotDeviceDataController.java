package com.iot.data.controller;

import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.utils.DateUtils;
import com.iot.common.enums.BusinessType;
import com.iot.common.utils.StringUtils;
import com.iot.data.domain.DeviceVariableOverviewPage;
import com.iot.data.service.DeviceRuntimeCommandService;
import com.iot.data.service.DeviceVariableOverviewService;
import com.iot.data.service.HistoryQuery;
import com.iot.data.service.HistorySample;
import com.iot.data.service.HistoryStore;
import com.iot.device.domain.IotDevice;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.service.IIotDeviceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * Device runtime data endpoints: latest values (realtime) and history query.
 *
 * @author iot
 */
@RestController
public class IotDeviceDataController extends BaseController
{
    /** 图表单变量最大返回点数，超出则后端按时间分桶聚合 */
    private static final int MAX_POINTS = 500;

    @Resource
    private HistoryStore historyStore;

    @Resource
    private IIotDeviceService iotDeviceService;

    @Resource
    private DeviceRuntimeCommandService runtimeCommandService;

    @Resource
    private DeviceVariableOverviewService deviceVariableOverviewService;

    /**
     * 设备详情「变量概览」：变量定义分页 + 当前页实时值。
     *
     * <p>变量列表和实时值一次返回，实时值只查当前页的 dataIdentifier，
     * 避免设备变量很多（2000+）时把全部实时值一次性传给前端。</p>
     */
    @PreAuthorize("@ss.hasPermi('iot:device:query')")
    @GetMapping("/iot/device/{deviceId}/variable-overview")
    public TableDataInfo variableOverview(@PathVariable("deviceId") Long deviceId,
                                          IotVarTplItem query,
                                          @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                          @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize)
    {
        DeviceVariableOverviewPage page = deviceVariableOverviewService.selectPage(
                deviceId, query, pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize);
        TableDataInfo data = getDataTable(page.getRows());
        data.setTotal(page.getTotal());
        return data;
    }

    /**
     * Latest values of a device (device detail "current value").
     */
    @PreAuthorize("@ss.hasPermi('iot:device:query')")
    @GetMapping("/iot/device/realtime/{deviceId}")
    public AjaxResult realtime(@PathVariable("deviceId") Long deviceId)
    {
        return success(runtimeCommandService.initializeInputDefaults(deviceId));
    }

    @PreAuthorize("@ss.hasPermi('data:runtime:write')")
    @Log(title = "设备变量下发", businessType = BusinessType.UPDATE)
    @PostMapping("/iot/device/runtime/write")
    public AjaxResult write(@RequestBody RuntimeValueRequest request)
    {
        runtimeCommandService.write(request.getDeviceId(), request.getVarItemId(), request.getValue());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('data:runtime:collect')")
    @Log(title = "设备主动采集", businessType = BusinessType.OTHER)
    @PostMapping("/iot/device/runtime/collect")
    public AjaxResult collect(@RequestBody RuntimeValueRequest request)
    {
        runtimeCommandService.collect(request.getDeviceId(), request.getVarItemId());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('data:runtime:write')")
    @Log(title = "设备变量手动录入", businessType = BusinessType.UPDATE)
    @PostMapping("/iot/device/runtime/input")
    public AjaxResult input(@RequestBody RuntimeValueRequest request)
    {
        return success(runtimeCommandService.input(
                request.getDeviceId(), request.getVarItemId(), request.getValue()));
    }

    /**
     * History query for charts.
     *
     * @param deviceId       device id (required)
     * @param dataIdentifier one or more identifiers, comma separated (optional -> all)
     * @param beginTime      start time (optional -> last 24h)
     * @param endTime        end time (optional -> now)
     * @param limit          max rows (optional)
     */
    @PreAuthorize("(#raw ? @ss.hasPermi('iot:deviceLog:export') : @ss.hasPermi('iot:deviceLog:list'))")
    @GetMapping("/iot/deviceLog/history")
    public AjaxResult history(@RequestParam("deviceId") Long deviceId,
                                   @RequestParam(value = "dataIdentifier", required = false) String dataIdentifier,
                                   @RequestParam(value = "beginTime", required = false) String beginTime,
                                   @RequestParam(value = "endTime", required = false) String endTime,
                                   @RequestParam(value = "limit", required = false) Integer limit,
                                   @RequestParam(value = "raw", required = false, defaultValue = "false") boolean raw)
    {
        IotDevice device = iotDeviceService.selectIotDeviceByDeviceId(deviceId);
        if (device == null)
        {
            return AjaxResult.error("设备不存在");
        }

        Date end = StringUtils.isNotEmpty(endTime) ? DateUtils.parseDate(endTime) : new Date();
        Date begin = StringUtils.isNotEmpty(beginTime)
                ? DateUtils.parseDate(beginTime)
                : new Date(end.getTime() - 24L * 60 * 60 * 1000);

        List<String> identifiers = new ArrayList<>();
        if (StringUtils.isNotEmpty(dataIdentifier))
        {
            for (String id : Arrays.asList(dataIdentifier.split(",")))
            {
                if (StringUtils.isNotEmpty(id))
                {
                    identifiers.add(id.trim());
                }
            }
        }

        HistoryQuery query = new HistoryQuery();
        query.setDeviceId(deviceId);
        query.setDeviceNo(device.getDeviceNo());
        query.setIdentifiers(identifiers.isEmpty() ? null : identifiers);
        query.setBegin(begin);
        query.setEnd(end);
        query.setLimit(limit);

        // 非原始下载：按时间范围计算分桶秒数，保证每个变量返回点数不超过 MAX_POINTS
        if (!raw)
        {
            long rangeSeconds = Math.max(1L, (end.getTime() - begin.getTime()) / 1000L);
            long interval = (long) Math.ceil((double) rangeSeconds / MAX_POINTS);
            query.setIntervalSeconds((int) Math.max(1L, interval));
            query.setAggregation("avg");
        }

        List<HistorySample> data = historyStore.query(query);
        return success(data);
    }

    public static class RuntimeValueRequest
    {
        private Long deviceId;
        private Long varItemId;
        private String value;

        public Long getDeviceId() { return deviceId; }
        public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
        public Long getVarItemId() { return varItemId; }
        public void setVarItemId(Long varItemId) { this.varItemId = varItemId; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
    }
}
