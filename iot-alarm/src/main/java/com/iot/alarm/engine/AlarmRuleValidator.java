package com.iot.alarm.engine;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.alarm.domain.AlarmRule;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Validates persisted alarm rule JSON contracts before they reach the runtime
 * evaluator. Invalid rules are rejected instead of silently never firing.
 */
@Component
public class AlarmRuleValidator
{
    private static final Set<String> TRIGGER_TYPES =
            new HashSet<>(Arrays.asList("variable", "variableCompare"));

    private static final Set<String> OPERATORS =
            new HashSet<>(Arrays.asList("=", "==", ">", "<", ">=", "<=", "!=", "<>"));

    private static final Set<String> ACTION_TYPES =
            new HashSet<>(Arrays.asList("collect", "send"));

    public void validate(AlarmRule rule)
    {
        validateConditions(rule);
        validateSchedule(rule);
        if (Integer.valueOf(1).equals(rule.getTriggerActionStatus()))
        {
            validateActions(rule.getTriggerActions(), "trigger");
        }
        if (Integer.valueOf(1).equals(rule.getRecoveryActionStatus()))
        {
            validateActions(rule.getRecoveryActions(), "recovery");
        }
    }

    private void validateConditions(AlarmRule rule)
    {
        JSONArray conditions = parseArray(rule.getAlarmRuleConditions(), "alarm conditions");
        if (conditions.isEmpty())
        {
            throw new ServiceException("At least one alarm condition is required");
        }
        for (int i = 0; i < conditions.size(); i++)
        {
            JSONObject condition = conditions.getJSONObject(i);
            if (condition == null)
            {
                throw invalid("condition", i, "must be an object");
            }
            String type = condition.getString("triggerType");
            if (!TRIGGER_TYPES.contains(type))
            {
                throw invalid("condition", i, "unsupported triggerType");
            }
            if (StringUtils.isEmpty(condition.getString("variable")))
            {
                throw invalid("condition", i, "variable is required");
            }
            if (!OPERATORS.contains(condition.getString("operator")))
            {
                throw invalid("condition", i, "unsupported operator");
            }
            if ("variable".equals(type))
            {
                Object value = condition.get("value");
                if (value == null || StringUtils.isEmpty(String.valueOf(value)))
                {
                    throw invalid("condition", i, "comparison value is required");
                }
            }
            if ("variableCompare".equals(type)
                    && StringUtils.isEmpty(condition.getString("compareVariable")))
            {
                throw invalid("condition", i, "compareVariable is required");
            }
        }
    }

    private void validateSchedule(AlarmRule rule)
    {
        if (StringUtils.isNotEmpty(rule.getEffectiveWeekdays()))
        {
            JSONArray weekdays = parseArray(rule.getEffectiveWeekdays(), "effective weekdays");
            if (weekdays.isEmpty())
            {
                throw new ServiceException("At least one effective weekday is required");
            }
            for (int i = 0; i < weekdays.size(); i++)
            {
                Integer day = weekdays.getInteger(i);
                if (day == null || day < 1 || day > 7)
                {
                    throw new ServiceException("Effective weekday must be between 1 and 7");
                }
            }
        }
        if (Integer.valueOf(1).equals(rule.getTimeMode()))
        {
            JSONArray ranges = parseArray(rule.getTimeRanges(), "time ranges");
            if (ranges.isEmpty())
            {
                throw new ServiceException("At least one effective time range is required");
            }
            for (int i = 0; i < ranges.size(); i++)
            {
                JSONObject range = ranges.getJSONObject(i);
                if (range == null || StringUtils.isEmpty(range.getString("startTime"))
                        || StringUtils.isEmpty(range.getString("endTime")))
                {
                    throw invalid("time range", i, "startTime and endTime are required");
                }
            }
        }
    }

    private void validateActions(String json, String phase)
    {
        JSONArray actions = parseArray(json, phase + " actions");
        if (actions.isEmpty())
        {
            throw new ServiceException("Enabled " + phase + " actions cannot be empty");
        }
        for (int i = 0; i < actions.size(); i++)
        {
            JSONObject action = actions.getJSONObject(i);
            if (action == null || !ACTION_TYPES.contains(action.getString("type")))
            {
                throw invalid(phase + " action", i, "unsupported action type");
            }
            if (StringUtils.isEmpty(action.getString("variable")))
            {
                throw invalid(phase + " action", i, "variable is required");
            }
            if ("send".equals(action.getString("type"))
                    && StringUtils.isEmpty(action.getString("value")))
            {
                throw invalid(phase + " action", i, "value is required");
            }
        }
    }

    private JSONArray parseArray(String json, String field)
    {
        if (StringUtils.isEmpty(json))
        {
            throw new ServiceException(field + " is required");
        }
        try
        {
            JSONArray array = JSON.parseArray(json);
            if (array == null)
            {
                throw new ServiceException(field + " must be a JSON array");
            }
            return array;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException(field + " is not valid JSON");
        }
    }

    private ServiceException invalid(String type, int index, String message)
    {
        return new ServiceException(type + " #" + (index + 1) + ": " + message);
    }
}
