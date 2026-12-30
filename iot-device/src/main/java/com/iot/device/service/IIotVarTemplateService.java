package com.iot.device.service;

import com.iot.device.domain.IotVarTemplate;
import java.util.List;

public interface IIotVarTemplateService
{
    IotVarTemplate selectIotVarTemplateByVarTplId(Long varTplId);
    List<IotVarTemplate> selectIotVarTemplateList(IotVarTemplate iotVarTemplate);
    int insertIotVarTemplate(IotVarTemplate iotVarTemplate);
    int updateIotVarTemplate(IotVarTemplate iotVarTemplate);
    int deleteIotVarTemplateByVarTplIds(Long[] varTplIds);
    int deleteIotVarTemplateByVarTplId(Long varTplId);

    void updateIotVarTemplateSort(String[] varTplIds, String[] sorts);

    /**
     * 复制变量模板：把源模板连同它下面的【分组】和【变量项】一起复制成一份新的。
     *
     * @param sourceVarTplId 源模板 ID
     * @param newName        新模板名称（由用户在弹框里输入）
     * @return 新模板的 ID
     */
    Long copyIotVarTemplate(Long sourceVarTplId, String newName);
}
