package com.iot.alarm.engine;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.alarm.domain.AlarmRule;
import com.iot.common.utils.StringUtils;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * Checks whether the current time falls inside a rule's effective schedule.
 */
public final class AlarmScheduleMatcher
{
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("H:mm:ss");

    private AlarmScheduleMatcher()
    {
    }

    public static boolean isEffective(AlarmRule rule, Date at)
    {
        if (rule == null)
        {
            return false;
        }
        LocalDateTime dateTime = toLocalDateTime(at);
        if (!matchWeekday(rule.getEffectiveWeekdays(), dateTime.getDayOfWeek()))
        {
            return false;
        }
        Integer timeMode = rule.getTimeMode();
        if (timeMode == null || timeMode == 0)
        {
            return true;
        }
        return matchTimeRanges(rule.getTimeRanges(), dateTime.toLocalTime());
    }

    private static boolean matchWeekday(String weekdaysJson, DayOfWeek dayOfWeek)
    {
        if (StringUtils.isEmpty(weekdaysJson))
        {
            // no config means always effective
            return true;
        }
        try
        {
            JSONArray arr = JSON.parseArray(weekdaysJson);
            if (arr == null || arr.isEmpty())
            {
                return true;
            }
            int target = toMondayBased(dayOfWeek);
            for (int i = 0; i < arr.size(); i++)
            {
                Integer day = arr.getInteger(i);
                if (day != null && day == target)
                {
                    return true;
                }
            }
            return false;
        }
        catch (Exception e)
        {
            return true;
        }
    }

    private static boolean matchTimeRanges(String rangesJson, LocalTime now)
    {
        if (StringUtils.isEmpty(rangesJson))
        {
            return true;
        }
        try
        {
            JSONArray arr = JSON.parseArray(rangesJson);
            if (arr == null || arr.isEmpty())
            {
                return true;
            }
            for (int i = 0; i < arr.size(); i++)
            {
                JSONObject range = arr.getJSONObject(i);
                if (range == null)
                {
                    continue;
                }
                LocalTime start = parseTime(range.getString("startTime"));
                LocalTime end = parseTime(range.getString("endTime"));
                if (start == null || end == null)
                {
                    continue;
                }
                if (inRange(now, start, end))
                {
                    return true;
                }
            }
            return false;
        }
        catch (Exception e)
        {
            return true;
        }
    }

    /**
     * Supports same-day ranges and overnight ranges (e.g. 22:00-06:00).
     */
    private static boolean inRange(LocalTime now, LocalTime start, LocalTime end)
    {
        if (start.equals(end))
        {
            return true;
        }
        if (start.isBefore(end) || start.equals(end))
        {
            return !now.isBefore(start) && !now.isAfter(end);
        }
        // overnight
        return !now.isBefore(start) || !now.isAfter(end);
    }

    private static LocalTime parseTime(String text)
    {
        if (StringUtils.isEmpty(text))
        {
            return null;
        }
        String value = text.trim();
        try
        {
            if (value.length() <= 5)
            {
                return LocalTime.parse(value, HM);
            }
            return LocalTime.parse(value, HMS);
        }
        catch (Exception e)
        {
            try
            {
                return LocalTime.parse(value);
            }
            catch (Exception ignored)
            {
                return null;
            }
        }
    }

    /** Frontend uses 1=Monday ... 7=Sunday */
    private static int toMondayBased(DayOfWeek dayOfWeek)
    {
        return dayOfWeek.getValue();
    }

    private static LocalDateTime toLocalDateTime(Date at)
    {
        Date value = at == null ? new Date() : at;
        return LocalDateTime.ofInstant(value.toInstant(), ZoneId.systemDefault());
    }
}
