package com.iot.device.service;

import com.iot.device.domain.IotVarTplGroup;

import java.util.List;

public interface IIotVarTplGroupService
{
    IotVarTplGroup selectIotVarTplGroupByVarGroupId(Long varGroupId);

    List<IotVarTplGroup> selectIotVarTplGroupList(IotVarTplGroup group);

    int insertIotVarTplGroup(IotVarTplGroup group);

    int updateIotVarTplGroup(IotVarTplGroup group);

    int deleteIotVarTplGroupByVarGroupIds(Long[] varGroupIds);

    /**
     * Enable grouping for a template: create default group "分组1" when empty,
     * and move all ungrouped variables into that group.
     */
    int enableGrouping(Long varTplId);

    /** Disable grouping flag only; keep group data for later re-enable. */
    int disableGrouping(Long varTplId);
}
