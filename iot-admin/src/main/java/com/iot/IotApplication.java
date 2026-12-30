package com.iot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启动程序
 * 
 * @author ruoyi
 */
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
@EnableScheduling
public class IotApplication
{
    static
    {
        // fastjson2 2.0.61 的 ASM 对象构造在部分模型上（例如 SysRole 里的原始 boolean 字段 flag）
        // 会生成错误的字段读取器，导致 Redis 里缓存的 LoginUser 解析失败、登录态被判成已过期。
        // 切到反射模式可以稳定规避；构造对象的开销略增，对本项目规模可以接受。
        if (System.getProperty("fastjson2.creator") == null)
        {
            System.setProperty("fastjson2.creator", "reflect");
        }
    }

    public static void main(String[] args)
    {
        // System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(IotApplication.class, args);

        System.out.println();
        System.out.println("  ┏━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┓");
        System.out.println("  ┃                                                        ┃");
        System.out.println("  ┃     🚀  IoT Service Platform Started Successfully      ┃");
        System.out.println("  ┃                                                        ┃");
        System.out.println("  ┃     ●  MQTT Broker         •  Online                   ┃");
        System.out.println("  ┃     ●  Device Management   •  Online                   ┃");
        System.out.println("  ┃     ●  Data Processing     •  Online                   ┃");
        System.out.println("  ┃                                                        ┃");
        System.out.println("  ┗━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┛");
        System.out.println();
    }
}
