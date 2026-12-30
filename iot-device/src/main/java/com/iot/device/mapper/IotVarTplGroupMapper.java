package com.iot.device.mapper;

import com.iot.device.domain.IotVarTplGroup;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface IotVarTplGroupMapper
{
    IotVarTplGroup selectIotVarTplGroupByVarGroupId(Long varGroupId);

    List<IotVarTplGroup> selectIotVarTplGroupList(IotVarTplGroup group);

    int insertIotVarTplGroup(IotVarTplGroup group);

    int updateIotVarTplGroup(IotVarTplGroup group);

    int deleteIotVarTplGroupByVarGroupId(Long varGroupId);

    int deleteIotVarTplGroupByVarGroupIds(Long[] varGroupIds);

    int countByVarTplId(Long varTplId);

    int assignUngroupedItems(@Param("varTplId") Long varTplId, @Param("varGroupId") Long varGroupId);

    int clearItemsGroup(@Param("varGroupId") Long varGroupId);

    int deleteItemsByVarGroupId(@Param("varGroupId") Long varGroupId);

    int moveItemsToGroup(@Param("fromGroupId") Long fromGroupId, @Param("toGroupId") Long toGroupId);
}
