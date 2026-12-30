package com.iot.alarm.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.iot.alarm.domain.AlarmRule;
import com.iot.alarm.domain.AlarmingVariableStatus;
import com.iot.alarm.engine.AlarmRuleEvaluator;
import com.iot.alarm.engine.AlarmRuleValidator;
import com.iot.alarm.engine.AlarmStateStore;
import com.iot.alarm.engine.AlarmValueFormatter;
import com.iot.alarm.mapper.AlarmRuleMapper;
import com.iot.alarm.service.IAlarmRuleService;
import com.iot.common.annotation.DataScope;
import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.system.service.ISysDeptService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Alarm rule Service implementation
 */
@Service
public class AlarmRuleServiceImpl implements IAlarmRuleService
{
    private static final TypeReference<List<Map<String, Object>>> JSON_LIST_TYPE =
            new TypeReference<List<Map<String, Object>>>() { };

    @Resource
    private AlarmRuleMapper alarmRuleMapper;

    @Resource
    private ISysDeptService deptService;

    @Resource
    private AlarmRuleEvaluator alarmRuleEvaluator;

    @Resource
    private AlarmStateStore alarmStateStore;

    @Resource
    private AlarmRuleValidator alarmRuleValidator;

    @Override
    public AlarmRule selectAlarmRuleById(Long id)
    {
        AlarmRule alarmRule = alarmRuleMapper.selectAlarmRuleById(id);
        checkAlarmRuleDataScope(alarmRule);
        enrichForFrontend(alarmRule);
        return alarmRule;
    }

    @Override
    @DataScope(deptAlias = "d")
    public List<AlarmRule> selectAlarmRuleList(AlarmRule alarmRule)
    {
        return alarmRuleMapper.selectAlarmRuleList(alarmRule);
    }

    @Override
    public int insertAlarmRule(AlarmRule alarmRule)
    {
        validateAlarmRule(alarmRule);
        fillDeptName(alarmRule);
        normalizeJsonFields(alarmRule);
        fillDefaultValue(alarmRule);
        alarmRuleValidator.validate(alarmRule);
        alarmRule.setCreateBy(SecurityUtils.getUserId());
        alarmRule.setCreateTime(DateUtils.getNowDate());
        int rows = alarmRuleMapper.insertAlarmRule(alarmRule);
        alarmRuleEvaluator.invalidateCache(alarmRule.getDeviceNo());
        return rows;
    }

    @Override
    public int updateAlarmRule(AlarmRule alarmRule)
    {
        if (alarmRule.getId() == null)
        {
            throw new ServiceException("Rule ID is required");
        }
        validateAlarmRule(alarmRule);
        checkAlarmRuleDataScope(alarmRuleMapper.selectAlarmRuleById(alarmRule.getId()));
        fillDeptName(alarmRule);
        normalizeJsonFields(alarmRule);
        fillDefaultValue(alarmRule);
        alarmRuleValidator.validate(alarmRule);
        alarmRule.setUpdateBy(SecurityUtils.getUserId());
        alarmRule.setUpdateTime(DateUtils.getNowDate());
        int rows = alarmRuleMapper.updateAlarmRule(alarmRule);
        alarmRuleEvaluator.invalidateCache();
        // A changed threshold/schedule/condition is a new evaluation baseline.
        // Clearing old edge state ensures the next matching report can trigger.
        alarmStateStore.clear(alarmRule.getId());
        return rows;
    }

    @Override
    public int deleteAlarmRuleByIds(Long[] ids)
    {
        for (Long id : ids)
        {
            checkAlarmRuleDataScope(alarmRuleMapper.selectAlarmRuleById(id));
        }
        int rows = alarmRuleMapper.deleteAlarmRuleByIds(ids);
        alarmRuleEvaluator.invalidateCache();
        for (Long id : ids)
        {
            alarmStateStore.clear(id);
        }
        return rows;
    }

    @Override
    public int deleteAlarmRuleById(Long id)
    {
        checkAlarmRuleDataScope(alarmRuleMapper.selectAlarmRuleById(id));
        int rows = alarmRuleMapper.deleteAlarmRuleById(id);
        alarmRuleEvaluator.invalidateCache();
        alarmStateStore.clear(id);
        return rows;
    }

    @Override
    public List<AlarmingVariableStatus> selectAlarmingVariableStatuses(String deviceNo)
    {
        if (StringUtils.isEmpty(deviceNo))
        {
            return Collections.emptyList();
        }
        List<AlarmRule> rules = alarmRuleMapper.selectEnabledRulesByDeviceNo(deviceNo);
        if (rules == null || rules.isEmpty())
        {
            return Collections.emptyList();
        }
        List<AlarmingVariableStatus> statuses = new ArrayList<>();
        for (AlarmRule rule : rules)
        {
            if (rule.getId() == null || !alarmStateStore.isAlarming(rule.getId()))
            {
                continue;
            }
            Set<String> identifiers = AlarmValueFormatter.collectVariableIdentifiers(rule.getAlarmRuleConditions());
            if (identifiers.isEmpty())
            {
                continue;
            }
            String content = StringUtils.isNotEmpty(rule.getAlarmPushContent())
                    ? rule.getAlarmPushContent()
                    : rule.getName();
            for (String variable : identifiers)
            {
                AlarmingVariableStatus status = new AlarmingVariableStatus();
                status.setVariable(variable);
                status.setRuleName(rule.getName());
                status.setContent(content);
                status.setAlarmLevel(rule.getAlarmLevel());
                statuses.add(status);
            }
        }
        return statuses;
    }

    private void validateAlarmRule(AlarmRule alarmRule)
    {
        if (StringUtils.isEmpty(alarmRule.getName()))
        {
            throw new ServiceException("Rule name is required");
        }
        if (alarmRule.getDeptId() == null)
        {
            throw new ServiceException("Dept is required");
        }
        if (StringUtils.isEmpty(alarmRule.getDeviceNo()))
        {
            throw new ServiceException("Device is required");
        }
        deptService.checkDeptDataScope(alarmRule.getDeptId());
    }

    private void fillDeptName(AlarmRule alarmRule)
    {
        if (alarmRule.getDeptId() != null && StringUtils.isEmpty(alarmRule.getDeptName()))
        {
            SysDept dept = deptService.selectDeptById(alarmRule.getDeptId());
            if (dept != null)
            {
                alarmRule.setDeptName(dept.getDeptName());
            }
        }
    }

    private void fillDefaultValue(AlarmRule alarmRule)
    {
        if (alarmRule.getType() == null)
        {
            alarmRule.setType(0);
        }
        if (alarmRule.getCombinationType() == null)
        {
            alarmRule.setCombinationType(0);
        }
        if (alarmRule.getAlarmStatus() == null)
        {
            alarmRule.setAlarmStatus(1);
        }
        if (alarmRule.getAlarmLevel() == null)
        {
            alarmRule.setAlarmLevel(0);
        }
        if (alarmRule.getTriggerActionStatus() == null)
        {
            alarmRule.setTriggerActionStatus(0);
        }
        if (alarmRule.getRecoveryActionStatus() == null)
        {
            alarmRule.setRecoveryActionStatus(0);
        }
        if (alarmRule.getRuleStatus() == null)
        {
            alarmRule.setRuleStatus(1);
        }
        if (alarmRule.getTimeMode() == null)
        {
            alarmRule.setTimeMode(0);
        }
        if (alarmRule.getEffectiveWeekdays() == null)
        {
            alarmRule.setEffectiveWeekdays("[1,2,3,4,5,6,7]");
        }
        if (alarmRule.getTimeRanges() == null && Integer.valueOf(1).equals(alarmRule.getTimeMode()))
        {
            alarmRule.setTimeRanges("[{\"startTime\":\"00:00\",\"endTime\":\"23:59\"}]");
        }
    }

    private void normalizeJsonFields(AlarmRule alarmRule)
    {
        if (alarmRule.getConditions() != null)
        {
            alarmRule.setAlarmRuleConditions(JSON.toJSONString(alarmRule.getConditions()));
        }
        if (alarmRule.getTriggerActionsList() != null)
        {
            alarmRule.setTriggerActions(JSON.toJSONString(alarmRule.getTriggerActionsList()));
        }
        if (alarmRule.getRecoveryActionsList() != null)
        {
            alarmRule.setRecoveryActions(JSON.toJSONString(alarmRule.getRecoveryActionsList()));
        }
    }

    private void enrichForFrontend(AlarmRule alarmRule)
    {
        if (alarmRule == null)
        {
            return;
        }
        if (StringUtils.isNotEmpty(alarmRule.getAlarmRuleConditions()))
        {
            alarmRule.setConditions(JSON.parseObject(alarmRule.getAlarmRuleConditions(), JSON_LIST_TYPE));
        }
        if (StringUtils.isNotEmpty(alarmRule.getTriggerActions()))
        {
            alarmRule.setTriggerActionsList(JSON.parseObject(alarmRule.getTriggerActions(), JSON_LIST_TYPE));
        }
        if (StringUtils.isNotEmpty(alarmRule.getRecoveryActions()))
        {
            alarmRule.setRecoveryActionsList(JSON.parseObject(alarmRule.getRecoveryActions(), JSON_LIST_TYPE));
        }
    }

    private void checkAlarmRuleDataScope(AlarmRule alarmRule)
    {
        if (alarmRule != null && alarmRule.getDeptId() != null)
        {
            deptService.checkDeptDataScope(alarmRule.getDeptId());
        }
    }
}
