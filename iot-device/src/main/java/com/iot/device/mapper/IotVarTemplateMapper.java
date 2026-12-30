package com.iot.device.mapper;

import com.iot.device.domain.IotVarTemplate;
import java.util.List;

public interface IotVarTemplateMapper
{
    IotVarTemplate selectIotVarTemplateByVarTplId(Long varTplId);
    List<IotVarTemplate> selectIotVarTemplateList(IotVarTemplate iotVarTemplate);
    int insertIotVarTemplate(IotVarTemplate iotVarTemplate);
    int updateIotVarTemplate(IotVarTemplate iotVarTemplate);
    int deleteIotVarTemplateByVarTplId(Long varTplId);
    int deleteIotVarTemplateByVarTplIds(Long[] varTplIds);
    String selectMaxVarTplNo(String prefix);

    int updateIotVarTemplateSort(IotVarTemplate iotVarTemplate);
}
