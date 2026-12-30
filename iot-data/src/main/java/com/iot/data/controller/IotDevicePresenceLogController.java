package com.iot.data.controller;

import com.iot.common.core.controller.BaseController;
import com.iot.common.core.page.TableDataInfo;
import com.iot.data.domain.IotDevicePresenceLog;
import com.iot.data.service.IIotDevicePresenceLogService;
import com.iot.device.domain.IotDevice;
import com.iot.device.service.IIotDeviceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * Device presence log endpoints.
 */
@RestController
@RequestMapping("/iot/deviceLog/presence")
public class IotDevicePresenceLogController extends BaseController
{
    @Resource
    private IIotDevicePresenceLogService presenceLogService;

    @Resource
    private IIotDeviceService iotDeviceService;

    @PreAuthorize("@ss.hasPermi('iot:deviceLog:list')")
    @GetMapping("/list")
    public TableDataInfo list(IotDevicePresenceLog query)
    {
        if (query.getDeviceId() == null)
        {
            return getDataTable(Collections.emptyList());
        }
        IotDevice device = iotDeviceService.selectIotDeviceByDeviceId(query.getDeviceId());
        if (device == null)
        {
            return getDataTable(Collections.emptyList());
        }
        startPage();
        List<IotDevicePresenceLog> list = presenceLogService.selectPresenceLogList(query);
        return getDataTable(list);
    }
}
