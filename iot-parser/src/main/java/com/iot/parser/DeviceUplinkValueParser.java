package com.iot.parser;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses supported device uplink JSON payloads into identifier/value pairs.
 *
 * <p>Supported formats:</p>
 * <ul>
 *   <li>{@code {"temperature": 23.5, "status": "ON"}}</li>
 *   <li>{@code [{"id":"temperature","value":23.5}]}</li>
 * </ul>
 *
 * <p>This parser is transport/domain neutral. Template binding and type
 * validation remain in the data layer.</p>
 */
public class DeviceUplinkValueParser
{
    public Map<String, Object> parse(String payload)
    {
        if (payload == null || payload.trim().isEmpty())
        {
            throw new IllegalArgumentException("device uplink payload is empty");
        }
        String text = payload.trim();
        Map<String, Object> result = new LinkedHashMap<>();
        if (text.startsWith("["))
        {
            JSONArray array = JSON.parseArray(text);
            for (int i = 0; i < array.size(); i++)
            {
                JSONObject item = array.getJSONObject(i);
                if (item == null)
                {
                    continue;
                }
                String identifier = item.getString("id");
                if (identifier != null && !identifier.trim().isEmpty())
                {
                    result.put(identifier, item.get("value"));
                }
            }
            return result;
        }

        JSONObject object = JSON.parseObject(text);
        if (object == null)
        {
            throw new IllegalArgumentException("device uplink payload must be a JSON object or array");
        }
        for (Map.Entry<String, Object> entry : object.entrySet())
        {
            if (entry.getKey() != null && !entry.getKey().trim().isEmpty())
            {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }
}
