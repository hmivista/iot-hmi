package com.iot.device.service.impl;

import com.iot.common.exception.ServiceException;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.device.domain.IotVarTemplate;
import com.iot.device.domain.IotVarTplGroup;
import com.iot.device.mapper.IotVarTemplateMapper;
import com.iot.device.mapper.IotVarTplGroupMapper;
import com.iot.device.service.IIotVarTemplateService;
import com.iot.device.service.IIotVarTplGroupService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

@Service
public class IotVarTplGroupServiceImpl implements IIotVarTplGroupService
{
    private static final String DEFAULT_GROUP_NAME = "分组1";

    @Resource
    private IotVarTplGroupMapper iotVarTplGroupMapper;

    @Resource
    private IotVarTemplateMapper iotVarTemplateMapper;

    @Resource
    private IIotVarTemplateService iotVarTemplateService;

    @Override
    public IotVarTplGroup selectIotVarTplGroupByVarGroupId(Long varGroupId)
    {
        IotVarTplGroup group = iotVarTplGroupMapper.selectIotVarTplGroupByVarGroupId(varGroupId);
        if (group == null)
        {
            throw new ServiceException("分组不存在或已删除");
        }
        iotVarTemplateService.selectIotVarTemplateByVarTplId(group.getVarTplId());
        return group;
    }

    @Override
    public List<IotVarTplGroup> selectIotVarTplGroupList(IotVarTplGroup group)
    {
        if (group == null || group.getVarTplId() == null)
        {
            throw new ServiceException("变量模板不能为空");
        }
        iotVarTemplateService.selectIotVarTemplateByVarTplId(group.getVarTplId());
        return iotVarTplGroupMapper.selectIotVarTplGroupList(group);
    }

    @Override
    public int insertIotVarTplGroup(IotVarTplGroup group)
    {
        validate(group);
        iotVarTemplateService.selectIotVarTemplateByVarTplId(group.getVarTplId());
        if (group.getSort() == null)
        {
            group.setSort(0L);
        }
        group.setDelFlag("0");
        group.setCreateBy(SecurityUtils.getUsername());
        group.setCreateTime(DateUtils.getNowDate());
        return iotVarTplGroupMapper.insertIotVarTplGroup(group);
    }

    @Override
    public int updateIotVarTplGroup(IotVarTplGroup group)
    {
        if (group == null || group.getVarGroupId() == null)
        {
            throw new ServiceException("分组ID不能为空");
        }
        IotVarTplGroup existing = selectIotVarTplGroupByVarGroupId(group.getVarGroupId());
        group.setVarTplId(existing.getVarTplId());
        validate(group);
        group.setUpdateBy(SecurityUtils.getUsername());
        group.setUpdateTime(DateUtils.getNowDate());
        return iotVarTplGroupMapper.updateIotVarTplGroup(group);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteIotVarTplGroupByVarGroupIds(Long[] varGroupIds)
    {
        if (varGroupIds == null || varGroupIds.length == 0)
        {
            return 0;
        }
        for (Long varGroupId : varGroupIds)
        {
            IotVarTplGroup group = selectIotVarTplGroupByVarGroupId(varGroupId);
            int total = iotVarTplGroupMapper.countByVarTplId(group.getVarTplId());
            if (total <= 1)
            {
                throw new ServiceException("至少保留一个分组");
            }
            // Cascade soft-delete variables in this group, then soft-delete the group
            iotVarTplGroupMapper.deleteItemsByVarGroupId(varGroupId);
            iotVarTplGroupMapper.deleteIotVarTplGroupByVarGroupId(varGroupId);
        }
        return varGroupIds.length;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int enableGrouping(Long varTplId)
    {
        iotVarTemplateService.selectIotVarTemplateByVarTplId(varTplId);
        IotVarTemplate patch = new IotVarTemplate();
        patch.setVarTplId(varTplId);
        patch.setGroupEnabled("1");
        patch.setUpdateBy(SecurityUtils.getUsername());
        patch.setUpdateTime(DateUtils.getNowDate());
        iotVarTemplateMapper.updateIotVarTemplate(patch);

        IotVarTplGroup query = new IotVarTplGroup();
        query.setVarTplId(varTplId);
        List<IotVarTplGroup> groups = iotVarTplGroupMapper.selectIotVarTplGroupList(query);
        Long defaultGroupId;
        if (groups == null || groups.isEmpty())
        {
            IotVarTplGroup created = new IotVarTplGroup();
            created.setVarTplId(varTplId);
            created.setGroupName(DEFAULT_GROUP_NAME);
            created.setSort(0L);
            created.setDelFlag("0");
            created.setCreateBy(SecurityUtils.getUsername());
            created.setCreateTime(DateUtils.getNowDate());
            iotVarTplGroupMapper.insertIotVarTplGroup(created);
            defaultGroupId = created.getVarGroupId();
        }
        else
        {
            defaultGroupId = groups.get(0).getVarGroupId();
        }
        iotVarTplGroupMapper.assignUngroupedItems(varTplId, defaultGroupId);
        return 1;
    }

    @Override
    public int disableGrouping(Long varTplId)
    {
        iotVarTemplateService.selectIotVarTemplateByVarTplId(varTplId);
        IotVarTemplate patch = new IotVarTemplate();
        patch.setVarTplId(varTplId);
        patch.setGroupEnabled("0");
        patch.setUpdateBy(SecurityUtils.getUsername());
        patch.setUpdateTime(DateUtils.getNowDate());
        return iotVarTemplateMapper.updateIotVarTemplate(patch);
    }

    private void validate(IotVarTplGroup group)
    {
        if (group.getVarTplId() == null)
        {
            throw new ServiceException("变量模板不能为空");
        }
        if (StringUtils.isEmpty(group.getGroupName()))
        {
            throw new ServiceException("分组名称不能为空");
        }
        String name = group.getGroupName().trim();
        if (name.length() > 100)
        {
            throw new ServiceException("分组名称不能超过100个字符");
        }
        group.setGroupName(name);
    }
}
