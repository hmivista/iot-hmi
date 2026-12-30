package com.iot.device.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.core.text.Convert;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.ArithmeticExpression;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.device.domain.IotVarTplGroup;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.mapper.IotVarTplGroupMapper;
import com.iot.device.mapper.IotVarTplItemMapper;
import com.iot.device.service.IIotVarTemplateService;
import com.iot.device.service.IIotVarTplItemService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class IotVarTplItemServiceImpl implements IIotVarTplItemService
{
    private static final Set<String> VAR_TYPES = setOf("DIRECT", "CALC", "INPUT");
    private static final Set<String> DATA_TYPES = setOf("NUMBER", "TEXT", "SWITCH", "ENUM");
    private static final Set<String> NUMBER_FORMATS = setOf(
            "INTEGER", "DECIMAL_1", "DECIMAL_2", "DECIMAL_3", "DECIMAL_4", "DECIMAL_ALL");
    private static final Set<String> STORAGE_MODES = setOf("ALL", "CHANGE", "INTERVAL");
    private static final Set<String> SWITCH_MODES = setOf("BOOLEAN", "NUMBER", "ON_OFF");
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{0,99}$");
    private static final Pattern ENUM_VALUE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");

    @Resource
    private IotVarTplItemMapper iotVarTplItemMapper;

    @Resource
    private IotVarTplGroupMapper iotVarTplGroupMapper;

    @Resource
    private IIotVarTemplateService iotVarTemplateService;

    @Override
    public IotVarTplItem selectIotVarTplItemByVarItemId(Long varItemId)
    {
        IotVarTplItem item = iotVarTplItemMapper.selectIotVarTplItemByVarItemId(varItemId);
        checkTemplateScope(item);
        return item;
    }

    @Override
    public List<IotVarTplItem> selectIotVarTplItemList(IotVarTplItem item)
    {
        if (item == null || item.getVarTplId() == null)
        {
            throw new ServiceException("变量模板不能为空");
        }
        // Keep the item query first: PageHelper applies pagination to the next SELECT.
        List<IotVarTplItem> result = iotVarTplItemMapper.selectIotVarTplItemList(item);
        iotVarTemplateService.selectIotVarTemplateByVarTplId(item.getVarTplId());
        return result;
    }

    @Override
    public int insertIotVarTplItem(IotVarTplItem item)
    {
        fillDefault(item);
        validate(item);
        item.setDelFlag("0");
        item.setCreateTime(DateUtils.getNowDate());
        item.setCreateBy(SecurityUtils.getUsername());
        return iotVarTplItemMapper.insertIotVarTplItem(item);
    }

    @Override
    public int updateIotVarTplItem(IotVarTplItem item)
    {
        if (item.getVarItemId() == null)
        {
            throw new ServiceException("变量ID不能为空");
        }
        fillDefault(item);
        validate(item);
        item.setUpdateTime(DateUtils.getNowDate());
        item.setUpdateBy(SecurityUtils.getUsername());
        return iotVarTplItemMapper.updateIotVarTplItem(item);
    }

    @Override
    public int deleteIotVarTplItemByVarItemIds(Long[] varItemIds)
    {
        if (varItemIds == null) return 0;
        for (Long varItemId : varItemIds)
        {
            checkTemplateScope(iotVarTplItemMapper.selectIotVarTplItemByVarItemId(varItemId));
            ensureNotReferenced(varItemId);
        }
        return iotVarTplItemMapper.deleteIotVarTplItemByVarItemIds(varItemIds);
    }

    @Override
    @Transactional
    public void updateIotVarTplItemSort(String[] varItemIds, String[] sorts)
    {
        if (varItemIds == null || sorts == null || varItemIds.length != sorts.length)
        {
            throw new ServiceException("排序参数不完整");
        }
        try
        {
            for (int i = 0; i < varItemIds.length; i++)
            {
                Long varItemId = Convert.toLong(varItemIds[i]);
                checkTemplateScope(iotVarTplItemMapper.selectIotVarTplItemByVarItemId(varItemId));
                IotVarTplItem item = new IotVarTplItem();
                item.setVarItemId(varItemId);
                item.setSort(Convert.toLong(sorts[i]));
                iotVarTplItemMapper.updateIotVarTplItemSort(item);
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("保存排序异常，请联系管理员");
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public int moveItemsToGroup(Long[] varItemIds, Long varGroupId)
    {
        if (varItemIds == null || varItemIds.length == 0)
        {
            throw new ServiceException("请选择要移动的变量");
        }
        if (varGroupId == null)
        {
            throw new ServiceException("目标分组不能为空");
        }
        IotVarTplGroup group = iotVarTplGroupMapper.selectIotVarTplGroupByVarGroupId(varGroupId);
        if (group == null)
        {
            throw new ServiceException("目标分组不存在或已删除");
        }
        iotVarTemplateService.selectIotVarTemplateByVarTplId(group.getVarTplId());
        for (Long varItemId : varItemIds)
        {
            IotVarTplItem item = iotVarTplItemMapper.selectIotVarTplItemByVarItemId(varItemId);
            checkTemplateScope(item);
            if (item == null || !group.getVarTplId().equals(item.getVarTplId()))
            {
                throw new ServiceException("变量与目标分组不属于同一模板");
            }
        }
        return iotVarTplItemMapper.updateVarGroupByItemIds(varItemIds, varGroupId);
    }

    private void validate(IotVarTplItem item)
    {
        if (item.getVarTplId() == null)
        {
            throw new ServiceException("变量模板不能为空");
        }
        iotVarTemplateService.selectIotVarTemplateByVarTplId(item.getVarTplId());
        if (item.getVarGroupId() != null)
        {
            IotVarTplGroup group = iotVarTplGroupMapper.selectIotVarTplGroupByVarGroupId(item.getVarGroupId());
            if (group == null || !item.getVarTplId().equals(group.getVarTplId()))
            {
                throw new ServiceException("所属分组无效");
            }
        }
        if (StringUtils.isEmpty(item.getVarName()))
        {
            throw new ServiceException("变量名称不能为空");
        }
        if (StringUtils.isEmpty(item.getDataIdentifier())
                || !IDENTIFIER_PATTERN.matcher(item.getDataIdentifier()).matches())
        {
            throw new ServiceException("变量标识符须以字母开头，且只能包含字母、数字和下划线");
        }
        if (!VAR_TYPES.contains(item.getVarType()))
        {
            throw new ServiceException("变量类型无效");
        }

        if ("DIRECT".equals(item.getVarType()))
        {
            validateDirect(item);
        }
        else if ("CALC".equals(item.getVarType()))
        {
            validateCalc(item);
        }
        else
        {
            validateInput(item);
        }

        IotVarTplItem exists = iotVarTplItemMapper.checkDataIdentifierUnique(item);
        if (exists != null)
        {
            throw new ServiceException("变量标识符已存在");
        }
    }

    private void validateDirect(IotVarTplItem item)
    {
        if (!DATA_TYPES.contains(item.getDataType()))
        {
            throw new ServiceException("直采变量数据类型无效");
        }
        if ("NUMBER".equals(item.getDataType()) && !NUMBER_FORMATS.contains(item.getNumberFormat()))
        {
            throw new ServiceException("数值精度无效");
        }
        if ("SWITCH".equals(item.getDataType()))
        {
            if (!SWITCH_MODES.contains(item.getSwitchValueMode()))
            {
                throw new ServiceException("开关值类型无效");
            }
            if (StringUtils.isEmpty(item.getSwitchOnLabel()) || StringUtils.isEmpty(item.getSwitchOffLabel()))
            {
                throw new ServiceException("请填写开关状态名称");
            }
        }
        if ("ENUM".equals(item.getDataType()))
        {
            validateEnumOptions(item.getEnumOptions());
            // Enum variables are observation-only; writable enum is not supported.
            if (!"RO".equals(item.getRwMode()))
            {
                throw new ServiceException("枚举类型仅支持只读");
            }
        }
        if (!STORAGE_MODES.contains(item.getStorageMode()))
        {
            throw new ServiceException("存储方式无效");
        }
        if ("INTERVAL".equals(item.getStorageMode())
                && (item.getStorageIntervalSeconds() == null || item.getStorageIntervalSeconds() <= 0))
        {
            throw new ServiceException("间隔存储时间必须大于0秒");
        }
        if (!"RO".equals(item.getRwMode()) && !"RW".equals(item.getRwMode())
                && !"WO".equals(item.getRwMode()))
        {
            throw new ServiceException("读写权限仅支持只读、读写或只写");
        }
    }

    private void validateEnumOptions(String optionsJson)
    {
        JSONArray options;
        try
        {
            options = JSON.parseArray(optionsJson);
        }
        catch (Exception e)
        {
            throw new ServiceException("枚举配置格式无效");
        }
        if (options == null || options.isEmpty())
        {
            throw new ServiceException("请至少添加一个枚举项");
        }
        Set<String> values = new HashSet<>();
        for (int i = 0; i < options.size(); i++)
        {
            JSONObject option = options.getJSONObject(i);
            String value = option == null ? null : option.getString("value");
            String label = option == null ? null : option.getString("label");
            if (StringUtils.isEmpty(value) || !ENUM_VALUE_PATTERN.matcher(value).matches())
            {
                throw new ServiceException("枚举值仅允许1-32位字母、数字、下划线和短横线");
            }
            if (!values.add(value))
            {
                throw new ServiceException("枚举值不能重复：" + value);
            }
            if (StringUtils.isEmpty(label))
            {
                throw new ServiceException("枚举描述不能为空");
            }
        }
    }

    private void validateCalc(IotVarTplItem item)
    {
        if (!NUMBER_FORMATS.contains(item.getNumberFormat()))
        {
            throw new ServiceException("数值精度无效");
        }
        if (!"ALL".equals(item.getCalcStorageMode()) && !"CHANGE".equals(item.getCalcStorageMode()))
        {
            throw new ServiceException("运算变量存储方式无效");
        }
        try
        {
            Set<Long> references = ArithmeticExpression.extractVariableIds(item.getCalcExpression());
            if (references.isEmpty())
            {
                throw new IllegalArgumentException("No variable reference");
            }
            validateFormulaReferencesAndCycles(item, references);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("公式有误，请检查变量编号");
        }
    }

    private void validateFormulaReferencesAndCycles(IotVarTplItem item, Set<Long> references)
    {
        IotVarTplItem query = new IotVarTplItem();
        query.setVarTplId(item.getVarTplId());
        List<IotVarTplItem> allItems = iotVarTplItemMapper.selectIotVarTplItemList(query);
        Map<Long, IotVarTplItem> itemMap = new HashMap<>();
        for (IotVarTplItem existing : allItems)
        {
            itemMap.put(existing.getVarItemId(), existing);
        }
        if (item.getVarItemId() != null)
        {
            itemMap.put(item.getVarItemId(), item);
        }
        for (Long id : references)
        {
            if (!itemMap.containsKey(id))
            {
                throw new ServiceException("公式有误，请检查变量编号");
            }
        }
        if (item.getVarItemId() != null)
        {
            detectCycle(item.getVarItemId(), itemMap, new HashSet<Long>(), new HashSet<Long>());
        }
    }

    private void detectCycle(Long id, Map<Long, IotVarTplItem> itemMap, Set<Long> visiting, Set<Long> visited)
    {
        if (visited.contains(id))
        {
            return;
        }
        if (!visiting.add(id))
        {
            throw new ServiceException("公式有误，运算变量不能循环引用");
        }
        IotVarTplItem item = itemMap.get(id);
        if (item != null && "CALC".equals(item.getVarType()) && StringUtils.isNotEmpty(item.getCalcExpression()))
        {
            Set<Long> references;
            try
            {
                references = ArithmeticExpression.extractVariableIds(item.getCalcExpression());
            }
            catch (Exception e)
            {
                throw new ServiceException("公式有误，请检查变量编号");
            }
            for (Long reference : references)
            {
                if (itemMap.containsKey(reference))
                {
                    detectCycle(reference, itemMap, visiting, visited);
                }
            }
        }
        visiting.remove(id);
        visited.add(id);
    }

    private void validateInput(IotVarTplItem item)
    {
        if (!"NUMBER".equals(item.getInputDataType()) && !"TEXT".equals(item.getInputDataType()))
        {
            throw new ServiceException("录入变量数据类型无效");
        }
        if ("NUMBER".equals(item.getInputDataType()) && StringUtils.isNotEmpty(item.getDefaultValue()))
        {
            try
            {
                new BigDecimal(item.getDefaultValue());
            }
            catch (NumberFormatException e)
            {
                throw new ServiceException("录入变量默认值必须是数值");
            }
        }
    }

    private void checkTemplateScope(IotVarTplItem item)
    {
        if (item == null)
        {
            throw new ServiceException("变量不存在");
        }
        iotVarTemplateService.selectIotVarTemplateByVarTplId(item.getVarTplId());
    }

    private void ensureNotReferenced(Long varItemId)
    {
        IotVarTplItem target = iotVarTplItemMapper.selectIotVarTplItemByVarItemId(varItemId);
        if (target == null) return;
        IotVarTplItem query = new IotVarTplItem();
        query.setVarTplId(target.getVarTplId());
        for (IotVarTplItem item : iotVarTplItemMapper.selectIotVarTplItemList(query))
        {
            if (!"CALC".equals(item.getVarType()) || StringUtils.isEmpty(item.getCalcExpression())) continue;
            try
            {
                if (ArithmeticExpression.extractVariableIds(item.getCalcExpression()).contains(varItemId))
                {
                    throw new ServiceException("变量已被运算公式引用，不能删除");
                }
            }
            catch (ServiceException e)
            {
                throw e;
            }
            catch (Exception ignored)
            {
                // Invalid formulas are rejected on save; do not block unrelated cleanup here.
            }
        }
    }

    private void fillDefault(IotVarTplItem item)
    {
        if (item.getVarType() == null) item.setVarType("DIRECT");
        if (item.getDataType() == null) item.setDataType(inferDataType(item.getDataFormat()));
        if (item.getNumberFormat() == null) item.setNumberFormat("INTEGER");
        if (item.getThousandsSep() == null) item.setThousandsSep("0");
        if (item.getSwitchValueMode() == null) item.setSwitchValueMode("BOOLEAN");
        if (item.getSwitchOnLabel() == null) item.setSwitchOnLabel("开");
        if (item.getSwitchOffLabel() == null) item.setSwitchOffLabel("关");
        if (item.getStorageMode() == null) item.setStorageMode(inferStorageMode(item));
        if (item.getCalcStorageMode() == null) item.setCalcStorageMode("CHANGE");
        if (item.getInputDataType() == null) item.setInputDataType("NUMBER");
        // 只在【没有值】的时候给默认 RO。
        //
        // 原来这里的条件是 (rwMode == null || "WO".equals(rwMode)) -> RO，
        // 会把用户明确选的"只写（WO）"也强行改成只读（RO），
        // 导致录入型变量在数据层永远显示为只读，前端"下发数据"也筛不出可写变量。
        // rw_mode 的真实含义：
        //   INPUT（录入型）  → WO 只写（平台写入，设备不读）
        //   CALC （运算型）  → RO 只读（平台算出来的）
        //   DIRECT（直采型）→ 尊重用户配置的 RW / RO / WO
        if (item.getRwMode() == null) item.setRwMode("RO");
        normalizeLegacyFields(item);
        if (item.getByteOrder() == null) item.setByteOrder("ABCD");
        if (item.getRegisterCount() == null) item.setRegisterCount(1);
        if (item.getScale() == null) item.setScale(BigDecimal.ONE);
        if (item.getOffset() == null) item.setOffset(BigDecimal.ZERO);
        if (item.getSort() == null) item.setSort(0L);
        if (item.getDisable() == null) item.setDisable("0");
    }

    private void normalizeLegacyFields(IotVarTplItem item)
    {
        if ("DIRECT".equals(item.getVarType()))
        {
            if ("NUMBER".equals(item.getDataType())) item.setDataFormat("DOUBLE");
            if ("TEXT".equals(item.getDataType()) || "ENUM".equals(item.getDataType())) item.setDataFormat("STRING");
            if ("SWITCH".equals(item.getDataType())) item.setDataFormat("BOOL");
            if (!"SWITCH".equals(item.getDataType()))
            {
                item.setSwitchValueMode(null);
                item.setSwitchOnLabel(null);
                item.setSwitchOffLabel(null);
            }
            if (!"ENUM".equals(item.getDataType())) item.setEnumOptions(null);
            else item.setRwMode("RO");
            item.setCalcExpression(null);
            item.setCalcStorageMode(null);
            item.setInputDataType(null);
            item.setDefaultValue(null);
            item.setStorageAll("ALL".equals(item.getStorageMode()) ? "1" : "0");
            item.setStorageChange("CHANGE".equals(item.getStorageMode()) ? "1" : "0");
            item.setStorageTimed("INTERVAL".equals(item.getStorageMode()) ? "1" : "0");
            if (!"INTERVAL".equals(item.getStorageMode())) item.setStorageIntervalSeconds(null);
        }
        else if ("CALC".equals(item.getVarType()))
        {
            item.setDataType("NUMBER");
            item.setDataFormat("DOUBLE");
            item.setSwitchValueMode(null);
            item.setSwitchOnLabel(null);
            item.setSwitchOffLabel(null);
            item.setEnumOptions(null);
            item.setStorageMode("CHANGE");
            item.setStorageIntervalSeconds(null);
            item.setInputDataType(null);
            item.setDefaultValue(null);
            item.setStorageAll("ALL".equals(item.getCalcStorageMode()) ? "1" : "0");
            item.setStorageChange("CHANGE".equals(item.getCalcStorageMode()) ? "1" : "0");
            item.setStorageTimed("0");
            item.setRwMode("RO");
        }
        else
        {
            item.setDataType("TEXT".equals(item.getInputDataType()) ? "TEXT" : "NUMBER");
            item.setDataFormat("TEXT".equals(item.getInputDataType()) ? "STRING" : "DOUBLE");
            item.setSwitchValueMode(null);
            item.setSwitchOnLabel(null);
            item.setSwitchOffLabel(null);
            item.setEnumOptions(null);
            item.setStorageMode("ALL");
            item.setStorageIntervalSeconds(null);
            item.setCalcExpression(null);
            item.setCalcStorageMode(null);
            item.setStorageAll("1");
            item.setStorageChange("0");
            item.setStorageTimed("0");
            // 录入型变量：平台写入、设备不读，读写权限就是【只写 WO】。
            // 原来这里写的是 RO（只读），语义正好反了 ——
            // 录入型明明是"人写进去"，不可能只读。
            item.setRwMode("WO");
        }
    }

    private String inferDataType(String dataFormat)
    {
        if ("STRING".equals(dataFormat)) return "TEXT";
        if ("BOOL".equals(dataFormat)) return "SWITCH";
        return "NUMBER";
    }

    private String inferStorageMode(IotVarTplItem item)
    {
        if ("1".equals(item.getStorageAll())) return "ALL";
        if ("1".equals(item.getStorageTimed())) return "INTERVAL";
        return "CHANGE";
    }

    private static Set<String> setOf(String... values)
    {
        Set<String> result = new HashSet<>();
        for (String value : values)
        {
            result.add(value);
        }
        return result;
    }
}
