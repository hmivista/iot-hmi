package com.iot.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据解析器管理器
 * 负责管理和调度不同的数据解析器
 * 
 * @author iot
 * @date 2026-05-18
 */
public class DataParserManager {
    
    private static final Logger log = LoggerFactory.getLogger(DataParserManager.class);
    
    private final List<DataParser> parsers;
    
    public DataParserManager() {
        this.parsers = new ArrayList<>();
        // 注册默认解析器
        registerDefaultParsers();
    }
    
    /**
     * 注册默认解析器
     */
    private void registerDefaultParsers() {
        registerParser(new JsonDataParser());
        log.info("已注册默认数据解析器: {}", parsers.size());
    }
    
    /**
     * 注册解析器
     */
    public void registerParser(DataParser parser) {
        if (parser != null) {
            parsers.add(parser);
            log.debug("注册数据解析器: {}", parser.getDataType());
        }
    }
    
    /**
     * 移除解析器
     */
    public void removeParser(String dataType) {
        parsers.removeIf(parser -> parser.getDataType().equals(dataType));
        log.debug("移除数据解析器: {}", dataType);
    }
    
    /**
     * 获取所有已注册的解析器
     */
    public List<DataParser> getParsers() {
        return new ArrayList<>(parsers);
    }
    
    /**
     * 自动检测并解析数据
     * 
     * @param rawData 原始数据
     * @return 解析结果
     */
    public Object parseAuto(byte[] rawData) {
        if (rawData == null || rawData.length == 0) {
            log.warn("原始数据为空");
            return null;
        }
        
        // 遍历所有解析器，找到第一个支持的解析器
        for (DataParser parser : parsers) {
            try {
                if (parser.supports(rawData)) {
                    log.trace("使用解析器: {}", parser.getDataType());
                    return parser.parse(rawData);
                }
            } catch (Exception e) {
                log.warn("解析器 {} 解析失败: {}", parser.getDataType(), e.getMessage());
            }
        }
        
        // 如果没有找到合适的解析器，返回原始数据
        log.warn("未找到支持的数据解析器，数据长度: {}", rawData.length);
        return createUnknownResponse(rawData);
    }
    
    /**
     * 自动检测并解析数据
     * 
     * @param rawData 原始数据
     * @return 解析结果
     */
    public Object parseAuto(String rawData) {
        if (rawData == null || rawData.trim().isEmpty()) {
            log.warn("原始数据为空");
            return null;
        }
        
        // 遍历所有解析器，找到第一个支持的解析器
        for (DataParser parser : parsers) {
            try {
                if (parser.supports(rawData)) {
                    log.trace("使用解析器: {}", parser.getDataType());
                    return parser.parse(rawData);
                }
            } catch (Exception e) {
                log.warn("解析器 {} 解析失败: {}", parser.getDataType(), e.getMessage());
            }
        }
        
        // 如果没有找到合适的解析器，返回原始数据
        log.warn("未找到支持的数据解析器");
        return createUnknownResponse(rawData);
    }
    
    /**
     * 使用指定类型的解析器解析数据
     * 
     * @param dataType 数据类型
     * @param rawData 原始数据
     * @return 解析结果
     */
    public Object parseByType(String dataType, byte[] rawData) {
        for (DataParser parser : parsers) {
            if (parser.getDataType().equalsIgnoreCase(dataType)) {
                log.debug("使用指定解析器: {}", dataType);
                return parser.parse(rawData);
            }
        }
        
        log.warn("未找到数据类型为 {} 的解析器", dataType);
        return createUnknownResponse(rawData);
    }
    
    /**
     * 使用指定类型的解析器解析数据
     * 
     * @param dataType 数据类型
     * @param rawData 原始数据
     * @return 解析结果
     */
    public Object parseByType(String dataType, String rawData) {
        for (DataParser parser : parsers) {
            if (parser.getDataType().equalsIgnoreCase(dataType)) {
                log.debug("使用指定解析器: {}", dataType);
                return parser.parse(rawData);
            }
        }
        
        log.warn("未找到数据类型为 {} 的解析器", dataType);
        return createUnknownResponse(rawData);
    }
    
    /**
     * 检测数据类型
     * 
     * @param rawData 原始数据
     * @return 数据类型
     */
    public String detectDataType(byte[] rawData) {
        for (DataParser parser : parsers) {
            try {
                if (parser.supports(rawData)) {
                    return parser.getDataType();
                }
            } catch (Exception e) {
                // 继续尝试下一个解析器
            }
        }
        return "UNKNOWN";
    }
    
    /**
     * 检测数据类型
     * 
     * @param rawData 原始数据
     * @return 数据类型
     */
    public String detectDataType(String rawData) {
        for (DataParser parser : parsers) {
            try {
                if (parser.supports(rawData)) {
                    return parser.getDataType();
                }
            } catch (Exception e) {
                // 继续尝试下一个解析器
            }
        }
        return "UNKNOWN";
    }
    
    /**
     * 创建未知数据类型的响应
     */
    private java.util.Map<String, Object> createUnknownResponse(byte[] rawData) {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("type", "unknown");
        result.put("dataLength", rawData != null ? rawData.length : 0);
        result.put("timestamp", System.currentTimeMillis());
        result.put("rawData", rawData != null ? bytesToHex(rawData) : "null");
        
        return result;
    }
    
    /**
     * 创建未知数据类型的响应
     */
    private java.util.Map<String, Object> createUnknownResponse(String rawData) {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("type", "unknown");
        result.put("timestamp", System.currentTimeMillis());
        result.put("rawData", rawData);
        
        return result;
    }
    
    /**
     * 字节数组转十六进制字符串
     */
    private String bytesToHex(byte[] bytes) {
        if (bytes == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }
}
