package com.iot.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * 数据解析应用示例
 * 展示如何在实际业务中使用数据解析器
 * 
 * @author iot
 * @date 2026-05-18
 */
public class DataParserExample {
    
    private static final Logger log = LoggerFactory.getLogger(DataParserExample.class);
    
    /**
     * 示例1: 处理物联网设备上报的JSON数据
     */
    public void handleDeviceJsonData(String jsonData) {
        log.info("处理设备JSON数据: {}", jsonData);
        
        // 解析JSON数据
        Map<String, Object> result = DataParserUtils.parseJson(jsonData);
        
        if (result != null) {
            // 提取设备ID
            String deviceId = (String) result.get("deviceId");
            log.info("设备ID: {}", deviceId);
            
            // 提取时间戳
            Object timestamp = result.get("deviceTimestamp");
            log.info("设备时间戳: {}", timestamp);
            
            // 提取数据负载
            Object payload = result.get("payload");
            log.info("数据负载: {}", payload);
            
            // 提取指标数据
            Object metrics = result.get("metrics");
            log.info("指标数据: {}", metrics);
        }
    }
    
    /**
     * 示例4: 自动检测并解析数据
     */
    public void handleUnknownData(String rawData) {
        log.info("处理未知类型数据: {}", rawData);
        
        // 检测数据类型
        String dataType = DataParserUtils.detectDataType(rawData);
        log.info("检测到的数据类型: {}", dataType);
        
        // 自动解析
        Object result = DataParserUtils.parse(rawData);
        
        if (result instanceof Map) {
            Map<String, Object> resultMap = (Map<String, Object>) result;
            String type = (String) resultMap.get("type");
            log.info("解析结果类型: {}", type);
            
            // 根据类型处理不同的数据
            switch (type) {
                case "object":
                case "array":
                    log.info("JSON数据解析成功");
                    break;
                case "error":
                    log.warn("数据解析失败: {}", resultMap.get("error"));
                    break;
                default:
                    log.info("数据解析完成");
            }
        }
    }
    
    /**
     * 示例5: 批量处理数据
     */
    public void handleBatchData(String[] dataList) {
        log.info("批量处理 {} 条数据", dataList.length);
        
        DataParserManager manager = DataParserUtils.getParserManager();
        
        for (int i = 0; i < dataList.length; i++) {
            String data = dataList[i];
            log.info("处理第 {} 条数据", i + 1);
            
            try {
                // 自动检测并解析
                Object result = manager.parseAuto(data);
                
                if (result != null) {
                    log.info("第 {} 条数据解析成功", i + 1);
                } else {
                    log.warn("第 {} 条数据解析失败", i + 1);
                }
            } catch (Exception e) {
                log.error("第 {} 条数据处理异常", i + 1, e);
            }
        }
    }
    
    /**
     * 示例6: 自定义解析器注册
     */
    public void registerCustomParser() {
        log.info("注册自定义解析器");
        
        DataParserManager manager = DataParserUtils.getParserManager();
        
        // 创建自定义解析器
        DataParser customParser = new DataParser() {
            @Override
            public Object parse(byte[] rawData) {
                // 实现自定义解析逻辑
                return "Custom parsed result";
            }
            
            @Override
            public Object parse(String rawData) {
                // 实现自定义解析逻辑
                return "Custom parsed result";
            }
            
            @Override
            public String getDataType() {
                return "CUSTOM";
            }
            
            @Override
            public boolean supports(byte[] rawData) {
                // 判断是否支持该数据格式
                return rawData != null && rawData.length > 0 && rawData[0] == 0x7F;
            }
            
            @Override
            public boolean supports(String rawData) {
                // 判断是否支持该数据格式
                return rawData != null && rawData.startsWith("7F");
            }
        };
        
        // 注册自定义解析器
        manager.registerParser(customParser);
        log.info("自定义解析器注册成功");
    }
    
    /**
     * 主函数 - 运行所有示例
     */
    public static void main(String[] args) {
        DataParserExample example = new DataParserExample();
        
        log.info("========================================");
        log.info("IoT数据解析器应用示例");
        log.info("========================================");
        
        // 示例1: JSON数据
        log.info("\n--- 示例1: JSON数据 ---");
        String jsonData = "{\"deviceId\":\"device001\",\"timestamp\":1621234567890,\"data\":{\"temperature\":25.5,\"humidity\":60.2}}";
        example.handleDeviceJsonData(jsonData);

        // 示例2: 未知数据类型
        log.info("\n--- 示例2: 未知数据类型 ---");
        String unknownData = "{\"deviceId\":\"device002\",\"value\":100}";
        example.handleUnknownData(unknownData);

        // 示例3: 批量处理
        log.info("\n--- 示例3: 批量处理 ---");
        String[] batchData = {
            "{\"deviceId\":\"device001\",\"value\":100}",
            "{\"deviceId\":\"device003\",\"value\":200}"
        };
        example.handleBatchData(batchData);
        
        log.info("\n========================================");
        log.info("所有示例执行完成");
        log.info("========================================");
    }
}
