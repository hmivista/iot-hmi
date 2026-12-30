package com.iot.device.service.impl;

import com.alibaba.fastjson2.JSON;
import com.iot.common.annotation.DataScope;
import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.text.Convert;
import com.iot.common.core.tenant.MainTenant;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.device.constant.IotDeviceStatus;
import com.iot.device.domain.IotDevice;
import com.iot.device.mapper.IotDeviceMapper;
import com.iot.device.service.IIotDeviceService;
import com.iot.system.service.ISysDeptService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 设备Service业务层处理
 *
 * @author codex
 * @date 2026-05-22
 */
@Service
public class IotDeviceServiceImpl implements IIotDeviceService
{
    @Resource
    private IotDeviceMapper iotDeviceMapper;

    @Resource
    private ISysDeptService deptService;

    @Override
    public IotDevice selectIotDeviceByDeviceId(Long deviceId)
    {
        IotDevice device = iotDeviceMapper.selectIotDeviceByDeviceId(deviceId);
        checkDeviceDataScope(device);
        return device;
    }

    @Override
    @DataScope(deptAlias = "d")
    public List<IotDevice> selectIotDeviceList(IotDevice iotDevice)
    {
        return iotDeviceMapper.selectIotDeviceList(iotDevice);
    }

    @Override
    public int insertIotDevice(IotDevice iotDevice)
    {
        iotDevice.setDeviceNo(generateDeviceNo());
        // 组织编号由租户上下文决定，不接受前端传入，避免设备挂到其他组织。
        String deptNo = TenantContext.getDeptNo();
        if (StringUtils.isEmpty(deptNo))
        {
            // 平台管理员在主库直接维护设备时，统一归入主租户，数据仍落主库。
            deptNo = MainTenant.DEPT_NO;
        }
        iotDevice.setDeptNo(deptNo);
        // 组织内新增设备默认挂在当前用户所属部门，前端不传也不会报“所属组织不能为空”。
        if (iotDevice.getDeptId() == null)
        {
            Long currentDeptId = SecurityUtils.getDeptId();
            if (currentDeptId == null)
            {
                // 平台管理员未绑定部门时，挂到主库根组织，保证设备有归属。
                currentDeptId = resolveRootDeptId();
            }
            iotDevice.setDeptId(currentDeptId);
        }
        validateDeviceIdentity(iotDevice);
        fillDefaultValue(iotDevice);
        iotDevice.setDelFlag("0");
        iotDevice.setCreateTime(DateUtils.getNowDate());
        iotDevice.setCreateBy(SecurityUtils.getUsername());
        try
        {
            return iotDeviceMapper.insertIotDevice(iotDevice);
        }
        catch (DuplicateKeyException e)
        {
            // 设备编号在租户库内唯一（uk_iot_device_device_no）；并发新增撞号时给出可读提示，
            // 避免前端只看到数据库原始报错。
            throw new ServiceException("设备编号已存在：" + iotDevice.getDeviceNo() + "，请重试");
        }
    }

    @Override
    public int updateIotDevice(IotDevice iotDevice)
    {
        validateDeviceIdentity(iotDevice);
        checkDeviceDataScope(iotDeviceMapper.selectIotDeviceByDeviceId(iotDevice.getDeviceId()));
        fillDefaultValue(iotDevice);
        iotDevice.setUpdateTime(DateUtils.getNowDate());
        iotDevice.setUpdateBy(SecurityUtils.getUsername());
        return iotDeviceMapper.updateIotDevice(iotDevice);
    }

    @Override
    public int deleteIotDeviceByDeviceIds(Long[] deviceIds)
    {
        for (Long deviceId : deviceIds)
        {
            checkDeviceDataScope(iotDeviceMapper.selectIotDeviceByDeviceId(deviceId));
        }
        return iotDeviceMapper.deleteIotDeviceByDeviceIds(deviceIds);
    }

    @Override
    public int deleteIotDeviceByDeviceId(Long deviceId)
    {
        checkDeviceDataScope(iotDeviceMapper.selectIotDeviceByDeviceId(deviceId));
        return iotDeviceMapper.deleteIotDeviceByDeviceId(deviceId);
    }

    @Override
    @Transactional
    public void updateIotDeviceSort(String[] deviceIds, String[] sorts)
    {
        try
        {
            for (int i = 0; i < deviceIds.length; i++)
            {
                Long deviceId = Convert.toLong(deviceIds[i]);
                checkDeviceDataScope(iotDeviceMapper.selectIotDeviceByDeviceId(deviceId));
                IotDevice device = new IotDevice();
                device.setDeviceId(deviceId);
                device.setSort(Convert.toLong(sorts[i]));
                iotDeviceMapper.updateIotDeviceSort(device);
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("保存排序异常，请联系管理员");
        }
    }

    /** 主库根组织，用作平台设备在未绑定部门时的归属。 */
    private Long resolveRootDeptId()
    {
        List<SysDept> depts = deptService.selectDeptList(new SysDept());
        if (depts != null && !depts.isEmpty())
        {
            for (SysDept dept : depts)
            {
                if (dept.getParentId() != null && dept.getParentId() == 0L)
                {
                    return dept.getDeptId();
                }
            }
            return depts.get(0).getDeptId();
        }
        return 100L;
    }

    private void validateDeviceIdentity(IotDevice iotDevice)
    {
        if (StringUtils.isEmpty(iotDevice.getDeviceName()))
        {
            throw new ServiceException("设备名称不能为空");
        }
        if (iotDevice.getDeptId() == null)
        {
            throw new ServiceException("所属组织不能为空");
        }
        deptService.checkDeptDataScope(iotDevice.getDeptId());
    }

    private void fillDefaultValue(IotDevice iotDevice)
    {
        if (iotDevice.getDisable() == null)
        {
            iotDevice.setDisable(IotDeviceStatus.ENABLED);
        }
        if (iotDevice.getSort() == null)
        {
            iotDevice.setSort(0L);
        }
        if (iotDevice.getOnlineStatus() == null)
        {
            iotDevice.setOnlineStatus("0");
        }
        if (iotDevice.getDeptId() == null && !SecurityUtils.isAdmin())
        {
            iotDevice.setDeptId(SecurityUtils.getDeptId());
        }
    }

    /**
     * 生成设备编号
     * 格式：D + yyyyMMdd + 4位序号，例如 D202507100001
     */
    private synchronized String generateDeviceNo()
    {
        String prefix = "D" + DateUtils.dateTimeNow("yyyyMMdd");
        String maxNo = iotDeviceMapper.selectMaxDeviceNo(prefix + "%");
        int seq = 1;
        if (StringUtils.isNotEmpty(maxNo) && maxNo.startsWith(prefix))
        {
            try
            {
                seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1;
            }
            catch (NumberFormatException e)
            {
                seq = 1;
            }
        }
        return prefix + String.format("%04d", seq);
    }

    private void checkDeviceDataScope(IotDevice device)
    {
        if (device != null)
        {
            deptService.checkDeptDataScope(device.getDeptId());
        }
    }
}