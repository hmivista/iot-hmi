package com.iot.alarm.engine;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.utils.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a readable snapshot of condition variable values at alarm/recovery time.
 */
public final class AlarmValueFormatter
{
    private AlarmValueFormatter()
    {
    }

    public static Set<String> collectVariableIdentifiers(String conditionsJson)
    {
        if (StringUtils.isEmpty(conditionsJson))
        {
            return Collections.emptySet();
        }
        JSONArray conditions;
        try
        {
            conditions = JSON.parseArray(conditionsJson);
        }
        catch (Exception e)
        {
            return Collections.emptySet();
        }
        if (conditions == null || conditions.isEmpty())
        {
            return Collections.emptySet();
        }

        Set<String> variables = new LinkedHashSet<>();
        for (int i = 0; i < conditions.size(); i++)
        {
            JSONObject condition = conditions.getJSONObject(i);
            if (condition == null)
            {
                continue;
            }
            String variable = firstNonEmpty(condition.getString("variable"), condition.getString("dataIdentifier"));
            if (StringUtils.isNotEmpty(variable))
            {
                variables.add(variable);
            }
            String compareVariable = firstNonEmpty(
                    condition.getString("compareVariable"),
                    condition.getString("compareDataIdentifier"));
            if (StringUtils.isNotEmpty(compareVariable))
            {
                variables.add(compareVariable);
            }
        }
        return variables;
    }

    public static String format(String conditionsJson, Map<String, String> values)
    {
        if (values == null || values.isEmpty())
        {
            return null;
        }
        Set<String> variables = collectVariableIdentifiers(conditionsJson);
        if (variables.isEmpty())
        {
            return null;
        }

        List<String> parts = new ArrayList<>();
        for (String variable : variables)
        {
            String value = values.get(variable);
            if (value != null)
            {
                parts.add(value);
            }
        }
        return parts.isEmpty() ? null : String.join(", ", parts);
    }

    private static String firstNonEmpty(String a, String b)
    {
        if (StringUtils.isNotEmpty(a))
        {
            return a;
        }
        return b;
    }
}
