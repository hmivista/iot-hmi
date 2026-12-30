package com.iot.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * 数据解析工具类
 * 提供便捷的数据解析方法
 * 
 * @author iot
 * @date 2026-05-18
 */
public class DataParserUtils {
    
    private static final Logger log = LoggerFactory.getLogger(DataParserUtils.class);
    
    private static final DataParserManager parserManager = new DataParserManager();
    
    /**
     * 自动解析数据
     * 
     * @param rawData 原始字节数据
     * @return 解析结果
     */
    public static Object parse(byte[] rawData) {
        return parserManager.parseAuto(rawData);
    }
    
    /**
     * 自动解析数据
     * 
     * @param rawData 原始字符串数据
     * @return 解析结果
     */
    public static Object parse(String rawData) {
        return parserManager.parseAuto(rawData);
    }
    
    /**
     * 使用指定类型的解析器解析数据
     * 
     * @param dataType 数据类型（JSON）
     * @param rawData 原始字节数据
     * @return 解析结果
     */
    public static Object parse(String dataType, byte[] rawData) {
        return parserManager.parseByType(dataType, rawData);
    }
    
    /**
     * 使用指定类型的解析器解析数据
     * 
     * @param dataType 数据类型（JSON）
     * @param rawData 原始字符串数据
     * @return 解析结果
     */
    public static Object parse(String dataType, String rawData) {
        return parserManager.parseByType(dataType, rawData);
    }
    
    /**
     * 检测数据类型
     * 
     * @param rawData 原始字节数据
     * @return 数据类型
     */
    public static String detectDataType(byte[] rawData) {
        return parserManager.detectDataType(rawData);
    }
    
    /**
     * 检测数据类型
     * 
     * @param rawData 原始字符串数据
     * @return 数据类型
     */
    public static String detectDataType(String rawData) {
        return parserManager.detectDataType(rawData);
    }
    
    /**
     * 解析JSON数据
     * 
     * @param rawData 原始数据
     * @return 解析结果
     */
    public static Map<String, Object> parseJson(byte[] rawData) {
        Object result = parserManager.parseByType("JSON", rawData);
        if (result instanceof Map) {
            return (Map<String, Object>) result;
        }
        return null;
    }
    
    /**
     * 解析JSON数据
     * 
     * @param rawData 原始数据
     * @return 解析结果
     */
    public static Map<String, Object> parseJson(String rawData) {
        Object result = parserManager.parseByType("JSON", rawData);
        if (result instanceof Map) {
            return (Map<String, Object>) result;
        }
        return null;
    }
    
    /**
     * 获取数据解析器管理器
     */
    public static DataParserManager getParserManager() {
        return parserManager;
    }
}
