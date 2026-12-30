package com.iot.alarm.engine;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.utils.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evaluates alarm rule conditions against a realtime value snapshot.
 *
 * <p>Parsed condition arrays are cached by JSON text so high-frequency uplink
 * evaluation does not re-parse the same rule on every message.
 */
public final class AlarmConditionMatcher
{
    private static final Logger log = LoggerFactory.getLogger(AlarmConditionMatcher.class);

    public static final int COMBINATION_AND = 0;
    public static final int COMBINATION_OR = 1;

    /** Soft bound to avoid unbounded growth if rule JSON texts churn. */
    private static final int MAX_PARSED_CACHE_SIZE = 2048;

    private static final ConcurrentHashMap<String, JSONArray> PARSED_CONDITIONS = new ConcurrentHashMap<>();

    private AlarmConditionMatcher()
    {
    }

    /**
     * @return MATCHED / NOT_MATCHED / INCONCLUSIVE. Callers must not treat
     *         INCONCLUSIVE as a recovery edge or the alarm will flap.
     */
    public static AlarmMatchResult evaluate(String conditionsJson, Integer combinationType, Map<String, String> values)
    {
        if (StringUtils.isEmpty(conditionsJson) || values == null || values.isEmpty())
        {
            return AlarmMatchResult.INCONCLUSIVE;
        }
        JSONArray conditions = parseConditions(conditionsJson);
        if (conditions == null || conditions.isEmpty())
        {
            return AlarmMatchResult.INCONCLUSIVE;
        }

        boolean andMode = combinationType == null || combinationType == COMBINATION_AND;
        boolean anyEvaluated = false;
        boolean anyTrue = false;
        boolean anyFalse = false;

        for (int i = 0; i < conditions.size(); i++)
        {
            JSONObject condition = conditions.getJSONObject(i);
            if (condition == null)
            {
                continue;
            }
            Boolean result = evaluateOne(condition, values);
            if (result == null)
            {
                // Missing operands: do not force AND=false (that caused false recoveries
                // and repeated alarm popups while the rule was already ALARMING).
                if (andMode)
                {
                    return AlarmMatchResult.INCONCLUSIVE;
                }
                continue;
            }
            anyEvaluated = true;
            if (result)
            {
                anyTrue = true;
                if (!andMode)
                {
                    return AlarmMatchResult.MATCHED;
                }
            }
            else
            {
                anyFalse = true;
                if (andMode)
                {
                    return AlarmMatchResult.NOT_MATCHED;
                }
            }
        }

        if (!anyEvaluated)
        {
            return AlarmMatchResult.INCONCLUSIVE;
        }
        if (andMode)
        {
            return anyFalse ? AlarmMatchResult.NOT_MATCHED : AlarmMatchResult.MATCHED;
        }
        return anyTrue ? AlarmMatchResult.MATCHED : AlarmMatchResult.NOT_MATCHED;
    }

    /** Convenience wrapper kept for callers that only need a boolean. */
    public static boolean matches(String conditionsJson, Integer combinationType, Map<String, String> values)
    {
        return evaluate(conditionsJson, combinationType, values) == AlarmMatchResult.MATCHED;
    }

    /**
     * @return Boolean result, or null when the condition is incomplete / values missing
     */
    private static Boolean evaluateOne(JSONObject condition, Map<String, String> values)
    {
        String triggerType = condition.getString("triggerType");
        if (StringUtils.isEmpty(triggerType))
        {
            return null;
        }
        String variable = firstNonEmpty(condition.getString("variable"), condition.getString("dataIdentifier"));
        String operator = condition.getString("operator");
        if (StringUtils.isEmpty(variable) || StringUtils.isEmpty(operator))
        {
            return null;
        }

        if ("variable".equals(triggerType))
        {
            String left = values.get(variable);
            if (left == null)
            {
                return null;
            }
            Object rawRight = condition.get("value");
            if (rawRight == null || StringUtils.isEmpty(String.valueOf(rawRight)))
            {
                return null;
            }
            return compare(left, operator, String.valueOf(rawRight));
        }

        if ("variableCompare".equals(triggerType))
        {
            String compareVariable = firstNonEmpty(
                    condition.getString("compareVariable"),
                    condition.getString("compareDataIdentifier"));
            if (StringUtils.isEmpty(compareVariable))
            {
                return null;
            }
            String left = values.get(variable);
            String right = values.get(compareVariable);
            if (left == null || right == null)
            {
                return null;
            }
            return compare(left, operator, right);
        }

        log.debug("unsupported alarm triggerType: {}", triggerType);
        return null;
    }

    private static Boolean compare(String leftRaw, String operator, String rightRaw)
    {
        BigDecimal left = toDecimal(leftRaw);
        BigDecimal right = toDecimal(rightRaw);
        if (left != null && right != null)
        {
            int cmp = left.compareTo(right);
            switch (operator)
            {
                case "=":
                case "==":
                case "eq":
                    return cmp == 0;
                case ">":
                case "gt":
                    return cmp > 0;
                case "<":
                case "lt":
                    return cmp < 0;
                case ">=":
                case "gte":
                    return cmp >= 0;
                case "<=":
                case "lte":
                    return cmp <= 0;
                case "!=":
                case "<>":
                case "ne":
                    return cmp != 0;
                default:
                    return false;
            }
        }

        // fallback string compare for non-numeric values
        int cmp = leftRaw.compareTo(rightRaw);
        switch (operator)
        {
            case "=":
            case "==":
            case "eq":
                return leftRaw.equals(rightRaw);
            case ">":
            case "gt":
                return cmp > 0;
            case "<":
            case "lt":
                return cmp < 0;
            case ">=":
            case "gte":
                return cmp >= 0;
            case "<=":
            case "lte":
                return cmp <= 0;
            case "!=":
            case "<>":
            case "ne":
                return !leftRaw.equals(rightRaw);
            default:
                return false;
        }
    }

    private static BigDecimal toDecimal(String raw)
    {
        if (raw == null)
        {
            return null;
        }
        String text = raw.trim();
        if (text.isEmpty())
        {
            return null;
        }
        try
        {
            return new BigDecimal(text);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static JSONArray parseConditions(String conditionsJson)
    {
        JSONArray cached = PARSED_CONDITIONS.get(conditionsJson);
        if (cached != null)
        {
            return cached;
        }
        try
        {
            JSONArray conditions = JSON.parseArray(conditionsJson);
            if (conditions == null)
            {
                return null;
            }
            if (PARSED_CONDITIONS.size() >= MAX_PARSED_CACHE_SIZE)
            {
                PARSED_CONDITIONS.clear();
            }
            PARSED_CONDITIONS.put(conditionsJson, conditions);
            return conditions;
        }
        catch (Exception e)
        {
            log.warn("invalid alarm conditions json: {}", e.getMessage());
            return null;
        }
    }

    /** Drop parsed condition cache after rule CRUD. */
    public static void clearParsedCache()
    {
        PARSED_CONDITIONS.clear();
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
