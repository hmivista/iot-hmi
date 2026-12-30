package com.iot.device.mapper;

import com.iot.device.domain.IotVarTplItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface IotVarTplItemMapper
{
    IotVarTplItem selectIotVarTplItemByVarItemId(Long varItemId);
    List<IotVarTplItem> selectIotVarTplItemList(IotVarTplItem item);
    int insertIotVarTplItem(IotVarTplItem item);
    int updateIotVarTplItem(IotVarTplItem item);
    int deleteIotVarTplItemByVarItemId(Long varItemId);
    int deleteIotVarTplItemByVarItemIds(Long[] varItemIds);
    int updateIotVarTplItemSort(IotVarTplItem item);
    IotVarTplItem checkDataIdentifierUnique(IotVarTplItem item);
    int updateVarGroupByItemIds(@Param("varItemIds") Long[] varItemIds, @Param("varGroupId") Long varGroupId);
}
