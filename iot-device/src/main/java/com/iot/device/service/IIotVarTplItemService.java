package com.iot.device.service;

import com.iot.device.domain.IotVarTplItem;
import java.util.List;

public interface IIotVarTplItemService
{
    IotVarTplItem selectIotVarTplItemByVarItemId(Long varItemId);
    List<IotVarTplItem> selectIotVarTplItemList(IotVarTplItem item);
    int insertIotVarTplItem(IotVarTplItem item);
    int updateIotVarTplItem(IotVarTplItem item);
    int deleteIotVarTplItemByVarItemIds(Long[] varItemIds);
    void updateIotVarTplItemSort(String[] varItemIds, String[] sorts);
    /** Move variables to another group under the same template. */
    int moveItemsToGroup(Long[] varItemIds, Long varGroupId);
}
