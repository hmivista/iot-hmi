package com.iot.parser;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * JSON格式数据解析器
 * 用于解析通用物联网JSON数据格式
 * 
 * @author iot
 * @date 2026-05-18
 */
public class JsonDataParser implements DataParser {
    
    private static final Logger log = LoggerFactory.getLogger(JsonDataParser.class);
    
    @Override
    public Object parse(byte[] rawData) {
        if (rawData == null || rawData.length == 0) {
            return null;
        }
        String jsonStr = new String(rawData, StandardCharsets.UTF_8);
        return parse(jsonStr);
    }
    
    @Override
    public Object parse(String rawData) {
        if (rawData == null || rawData.trim().isEmpty()) {
            return null;
        }
        
        try {
            // 尝试解析为JSON对象
            if (rawData.trim().startsWith("{")) {
                JSONObject jsonObject = JSON.parseObject(rawData);
                return parseJsonObject(jsonObject);
            } 
            // 尝试解析为JSON数组
            else if (rawData.trim().startsWith("[")) {
                JSONArray jsonArray = JSON.parseArray(rawData);
                return parseJsonArray(jsonArray);
            }
            // 简单JSON值
            else {
                return JSON.parse(rawData);
            }
        } catch (Exception e) {
            log.error("JSON数据解析失败: {}", rawData, e);
            return createErrorResponse(rawData, e.getMessage());
        }
    }
    
    @Override
    public String getDataType() {
        return "JSON";
    }
    
    @Override
    public boolean supports(byte[] rawData) {
        if (rawData == null || rawData.length == 0) {
            return false;
        }
        try {
            String jsonStr = new String(rawData, StandardCharsets.UTF_8).trim();
            return jsonStr.startsWith("{") || jsonStr.startsWith("[");
        } catch (Exception e) {
            return false;
        }
    }
    
    @Override
    public boolean supports(String rawData) {
        if (rawData == null || rawData.trim().isEmpty()) {
            return false;
        }
        String trimmed = rawData.trim();
        return trimmed.startsWith("{") || trimmed.startsWith("[");
    }
    
    /**
     * 解析JSON对象
     */
    private Map<String, Object> parseJsonObject(JSONObject jsonObject) {
        Map<String, Object> result = new HashMap<>();
        result.put("type", "object");
        result.put("data", jsonObject);
        result.put("timestamp", System.currentTimeMillis());
        
        // 提取常见的物联网数据字段
        if (jsonObject.containsKey("deviceId")) {
            result.put("deviceId", jsonObject.getString("deviceId"));
        }
        if (jsonObject.containsKey("timestamp")) {
            result.put("deviceTimestamp", jsonObject.get("timestamp"));
        }
        if (jsonObject.containsKey("data")) {
            result.put("payload", jsonObject.get("data"));
        }
        if (jsonObject.containsKey("metrics")) {
            result.put("metrics", jsonObject.get("metrics"));
        }
        
        return result;
    }
    
    /**
     * 解析JSON数组
     */
    private Map<String, Object> parseJsonArray(JSONArray jsonArray) {
        Map<String, Object> result = new HashMap<>();
        result.put("type", "array");
        result.put("data", jsonArray);
        result.put("count", jsonArray.size());
        result.put("timestamp", System.currentTimeMillis());
        
        return result;
    }
    
    /**
     * 创建错误响应
     */
    private Map<String, Object> createErrorResponse(String rawData, String error) {
        Map<String, Object> result = new HashMap<>();
        result.put("type", "error");
        result.put("rawData", rawData);
        result.put("error", error);
        result.put("timestamp", System.currentTimeMillis());
        
        return result;
    }
}
