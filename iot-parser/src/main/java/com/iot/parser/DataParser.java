package com.iot.parser;

/**
 * 数据解析器接口
 * 定义通用的数据解析规范
 * 
 * @author iot
 * @date 2026-05-18
 */
public interface DataParser {
    
    /**
     * 解析原始数据
     * 
     * @param rawData 原始字节数据
     * @return 解析后的数据对象
     */
    Object parse(byte[] rawData);
    
    /**
     * 解析原始数据
     * 
     * @param rawData 原始字符串数据
     * @return 解析后的数据对象
     */
    Object parse(String rawData);
    
    /**
     * 获取解析器支持的数据类型
     * 
     * @return 数据类型标识
     */
    String getDataType();
    
    /**
     * 验证数据格式是否支持
     * 
     * @param rawData 原始数据
     * @return 是否支持该数据格式
     */
    boolean supports(byte[] rawData);
    
    /**
     * 验证数据格式是否支持
     * 
     * @param rawData 原始数据
     * @return 是否支持该数据格式
     */
    boolean supports(String rawData);
}
