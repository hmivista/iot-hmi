package com.iot.device.service.impl;

import com.iot.common.annotation.DataScope;
import com.iot.common.core.text.Convert;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.device.domain.IotVarTemplate;
import com.iot.device.domain.IotVarTplGroup;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.mapper.IotVarTemplateMapper;
import com.iot.device.service.IIotVarTemplateService;
import com.iot.system.service.ISysDeptService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

@Service
public class IotVarTemplateServiceImpl implements IIotVarTemplateService
{
    @Resource
    private IotVarTemplateMapper iotVarTemplateMapper;

    // 复制模板时要用到分组表和变量项表
    @Resource
    private com.iot.device.mapper.IotVarTplGroupMapper iotVarTplGroupMapper;

    @Resource
    private com.iot.device.mapper.IotVarTplItemMapper iotVarTplItemMapper;

    @Resource
    private ISysDeptService deptService;

    @Override
    public IotVarTemplate selectIotVarTemplateByVarTplId(Long varTplId)
    {
        IotVarTemplate template = iotVarTemplateMapper.selectIotVarTemplateByVarTplId(varTplId);
        checkDataScope(template);
        return template;
    }

    @Override
    @DataScope(deptAlias = "d")
    public List<IotVarTemplate> selectIotVarTemplateList(IotVarTemplate iotVarTemplate)
    {
        return iotVarTemplateMapper.selectIotVarTemplateList(iotVarTemplate);
    }

    @Override
    public int insertIotVarTemplate(IotVarTemplate iotVarTemplate)
    {
        validate(iotVarTemplate);
        iotVarTemplate.setVarTplNo(generateVarTplNo());
        fillDefault(iotVarTemplate);
        iotVarTemplate.setDelFlag("0");
        iotVarTemplate.setCreateTime(DateUtils.getNowDate());
        iotVarTemplate.setCreateBy(SecurityUtils.getUsername());
        return iotVarTemplateMapper.insertIotVarTemplate(iotVarTemplate);
    }

    @Override
    public int updateIotVarTemplate(IotVarTemplate iotVarTemplate)
    {
        validate(iotVarTemplate);
        IotVarTemplate existing = iotVarTemplateMapper.selectIotVarTemplateByVarTplId(iotVarTemplate.getVarTplId());
        checkDataScope(existing);
        if (existing != null && existing.getDeptId() != null && iotVarTemplate.getDeptId() != null
                && !existing.getDeptId().equals(iotVarTemplate.getDeptId())
                && countDeviceBind(iotVarTemplate.getVarTplId()) > 0)
        {
            throw new ServiceException("该变量模板已被设备绑定，不支持更改组织");
        }
        fillDefault(iotVarTemplate);
        iotVarTemplate.setUpdateTime(DateUtils.getNowDate());
        iotVarTemplate.setUpdateBy(SecurityUtils.getUsername());
        return iotVarTemplateMapper.updateIotVarTemplate(iotVarTemplate);
    }

    @Override
    public int deleteIotVarTemplateByVarTplIds(Long[] varTplIds)
    {
        for (Long varTplId : varTplIds)
        {
            IotVarTemplate template = iotVarTemplateMapper.selectIotVarTemplateByVarTplId(varTplId);
            checkDataScope(template);
            assertNotBoundByDevice(template);
        }
        return iotVarTemplateMapper.deleteIotVarTemplateByVarTplIds(varTplIds);
    }

    @Override
    public int deleteIotVarTemplateByVarTplId(Long varTplId)
    {
        IotVarTemplate template = iotVarTemplateMapper.selectIotVarTemplateByVarTplId(varTplId);
        checkDataScope(template);
        assertNotBoundByDevice(template);
        return iotVarTemplateMapper.deleteIotVarTemplateByVarTplId(varTplId);
    }

    /**
     * 复制变量模板。
     *
     * 变量模板是三层结构：
     *   iot_var_template            模板主表
     *     └── iot_var_tpl_group     分组   （靠 var_tpl_id 关联）
     *           └── iot_var_tpl_item 变量项（靠 var_group_id 关联）
     * 复制必须三层都做，而且变量项的 var_group_id 必须【重映射】到新分组，
     * 否则会挂到原模板的分组上，数据就串了。
     *
     * 唯一约束：iot_var_tpl_item 上有 uk_var_tpl_data_identifier (var_tpl_id, data_identifier)。
     * 因为是组合唯一、新模板的 var_tpl_id 已变，所以 data_identifier 可原样保留。
     */
    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public Long copyIotVarTemplate(Long sourceVarTplId, String newName)
    {
        if (sourceVarTplId == null) {
            throw new ServiceException("缺少源模板 ID");
        }
        if (newName == null || newName.trim().isEmpty()) {
            throw new ServiceException("模板名称不能为空");
        }
        newName = newName.trim();
    
        // ① 源模板必须存在
        IotVarTemplate source = iotVarTemplateMapper.selectIotVarTemplateByVarTplId(sourceVarTplId);
        if (source == null) {
            throw new ServiceException("源模板不存在或已被删除");
        }
    
        // ② 新名称不能和已有的重复
        IotVarTemplate probe = new IotVarTemplate();
        probe.setVarTplName(newName);
        java.util.List<IotVarTemplate> same = iotVarTemplateMapper.selectIotVarTemplateList(probe);
        if (same != null && !same.isEmpty()) {
            throw new ServiceException("模板名称「" + newName + "」已存在");
        }
    
        // ③ 复制主表：清主键让库自增 + 用新名称 + 重新生成模板编号
        IotVarTemplate copy = new IotVarTemplate();
        org.springframework.beans.BeanUtils.copyProperties(source, copy);
        copy.setVarTplId(null);
        copy.setVarTplName(newName);
        copy.setVarTplNo(generateVarTplNo());
        copy.setDelFlag("0");
        copy.setCreateTime(DateUtils.getNowDate());
        copy.setCreateBy(SecurityUtils.getUsername());
        copy.setUpdateTime(null);
        copy.setUpdateBy(null);
        iotVarTemplateMapper.insertIotVarTemplate(copy);
    
        // ④ 取回新模板 ID：用刚生成的唯一编号反查（不依赖 useGeneratedKeys 回填）
        IotVarTemplate newProbe = new IotVarTemplate();
        newProbe.setVarTplNo(copy.getVarTplNo());
        java.util.List<IotVarTemplate> created = iotVarTemplateMapper.selectIotVarTemplateList(newProbe);
        if (created == null || created.isEmpty()) {
            throw new ServiceException("复制失败：未能取回新模板");
        }
        Long newTplId = created.get(0).getVarTplId();
    
        // ⑤ 复制分组，并建立「旧分组ID → 新分组ID」映射（关键）
        java.util.Map<Long, Long> groupIdMap = new java.util.HashMap<>();
        IotVarTplGroup groupQuery = new IotVarTplGroup();
        groupQuery.setVarTplId(sourceVarTplId);
        java.util.List<IotVarTplGroup> groups = iotVarTplGroupMapper.selectIotVarTplGroupList(groupQuery);
        for (IotVarTplGroup g : groups) {
            Long oldGroupId = g.getVarGroupId();
            g.setVarGroupId(null);
            g.setVarTplId(newTplId);
            g.setDelFlag("0");
            g.setCreateTime(DateUtils.getNowDate());
            g.setCreateBy(SecurityUtils.getUsername());
            iotVarTplGroupMapper.insertIotVarTplGroup(g);
    
            IotVarTplGroup gProbe = new IotVarTplGroup();
            gProbe.setVarTplId(newTplId);
            gProbe.setGroupName(g.getGroupName());
            java.util.List<IotVarTplGroup> ng = iotVarTplGroupMapper.selectIotVarTplGroupList(gProbe);
            if (ng != null && !ng.isEmpty()) {
                groupIdMap.put(oldGroupId, ng.get(0).getVarGroupId());
            }
        }
    
        // ⑥ 复制变量项，用映射表把 var_group_id 换成新分组
        IotVarTplItem itemQuery = new IotVarTplItem();
        itemQuery.setVarTplId(sourceVarTplId);
        java.util.List<IotVarTplItem> items = iotVarTplItemMapper.selectIotVarTplItemList(itemQuery);
        for (IotVarTplItem it : items) {
            it.setVarItemId(null);
            it.setVarTplId(newTplId);
            if (it.getVarGroupId() != null) {
                it.setVarGroupId(groupIdMap.get(it.getVarGroupId()));
            }
            it.setDelFlag("0");
            it.setCreateTime(DateUtils.getNowDate());
            it.setCreateBy(SecurityUtils.getUsername());
            iotVarTplItemMapper.insertIotVarTplItem(it);
        }
    
        return newTplId;
    }

    @Override
    @Transactional
    public void updateIotVarTemplateSort(String[] varTplIds, String[] sorts)
    {
        try
        {
            for (int i = 0; i < varTplIds.length; i++)
            {
                Long varTplId = Convert.toLong(varTplIds[i]);
                checkDataScope(iotVarTemplateMapper.selectIotVarTemplateByVarTplId(varTplId));
                IotVarTemplate template = new IotVarTemplate();
                template.setVarTplId(varTplId);
                template.setSort(Convert.toLong(sorts[i]));
                iotVarTemplateMapper.updateIotVarTemplateSort(template);
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("保存排序异常，请联系管理员");
        }
    }

    private synchronized String generateVarTplNo()
    {
        String prefix = "VT" + DateUtils.dateTimeNow("yyyyMMdd");
        String maxNo = iotVarTemplateMapper.selectMaxVarTplNo(prefix + "%");
        int seq = 1;
        if (StringUtils.isNotEmpty(maxNo) && maxNo.startsWith(prefix))
        {
            try { seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1; }
            catch (NumberFormatException e) { seq = 1; }
        }
        return prefix + String.format("%04d", seq);
    }

    private void validate(IotVarTemplate t)
    {
        if (StringUtils.isEmpty(t.getVarTplName()))
        {
            throw new ServiceException("变量模板名称不能为空");
        }
        if (t.getDeptId() == null)
        {
            throw new ServiceException("所属组织不能为空");
        }
        deptService.checkDeptDataScope(t.getDeptId());
    }

    private void fillDefault(IotVarTemplate t)
    {
        if (t.getSort() == null) t.setSort(0L);
        if (t.getDeptId() == null && !SecurityUtils.isAdmin())
        {
            t.setDeptId(SecurityUtils.getDeptId());
        }
    }

    private void checkDataScope(IotVarTemplate t)
    {
        if (t != null) deptService.checkDeptDataScope(t.getDeptId());
    }

    private int countDeviceBind(Long varTplId)
    {
        if (varTplId == null)
        {
            return 0;
        }
        IotVarTemplate template = iotVarTemplateMapper.selectIotVarTemplateByVarTplId(varTplId);
        return template != null && template.getDeviceBindCount() != null ? template.getDeviceBindCount() : 0;
    }

    private void assertNotBoundByDevice(IotVarTemplate template)
    {
        if (template == null)
        {
            return;
        }
        int bindCount = template.getDeviceBindCount() != null ? template.getDeviceBindCount() : 0;
        if (bindCount > 0)
        {
            throw new ServiceException("变量模板已被设备绑定，无法删除，请先解除设备绑定");
        }
    }
}
