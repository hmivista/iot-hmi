package com.iot.framework.config;

import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.filter.Filter;
import com.iot.common.constant.Constants;

/**
 * Redis使用FastJson序列化
 *
 * 写入格式：v2:{类全名}\n{纯 JSON}。
 *
 * 早先是直接 {@code JSON.toJSONString(t, WriteClassName)}，带类型写入后 Set/List 会被写成
 * {@code Set["*:*:*"]} 这类带类型前缀的形式（LoginUser 的 permissions 就是 Set），读回时必须在
 * autoType 白名单里解析；而 fastjson2 不同小版本对这种形式的解析并不完全一致，会偶发
 * "read field .../illegal input error"，表现出来就是登录态被误判成已过期。
 *
 * 现在把类型单独放在行首、正文保持纯 JSON，读取时按行首的类型还原，既不需要 autoType，
 * 也不会再受集合元素类型写法的影响。
 *
 * @author ruoyi
 */
public class FastJson2JsonRedisSerializer<T> implements RedisSerializer<T>
{
    private static final Logger log = LoggerFactory.getLogger(FastJson2JsonRedisSerializer.class);

    public static final Charset DEFAULT_CHARSET = Charset.forName("UTF-8");

    /** 新格式前缀，用来和改造前写入的旧格式区分 */
    private static final String PREFIX = "v2:";

    static final Filter AUTO_TYPE_FILTER = JSONReader.autoTypeFilter(Constants.JSON_WHITELIST_STR);

    /** 匹配除根节点外任意层级的多余 "@type" 字段（含其后的逗号），仅旧格式回退时使用 */
    private static final Pattern TYPE_PATTERN = Pattern.compile("\"@type\"\\s*:\\s*\"[^\"]*\"\\s*,?");

    /** 匹配根节点最前面的 "@type"，用于旧格式按具体类型反序列化 */
    private static final Pattern ROOT_TYPE_PATTERN = Pattern.compile("^\\{\\s*\"@type\"\\s*:\\s*\"([^\"]+)\"");

    /** 允许按类型全名还原的包前缀：业务类 + 包装类型/集合，避免任意类被反序列化 */
    private static final String[] ALLOWED_TYPE_PREFIX =
        { "com.iot", "java.lang.", "java.util.", "java.math.", "java.time." };

    private Class<T> clazz;

    public FastJson2JsonRedisSerializer(Class<T> clazz)
    {
        super();
        this.clazz = clazz;
    }

    @Override
    public byte[] serialize(T t) throws SerializationException
    {
        if (t == null)
        {
            return new byte[0];
        }
        String payload = PREFIX + t.getClass().getName() + "\n" + JSON.toJSONString(t);
        return payload.getBytes(DEFAULT_CHARSET);
    }

    @Override
    public T deserialize(byte[] bytes) throws SerializationException
    {
        if (bytes == null || bytes.length <= 0)
        {
            return null;
        }
        String str = new String(bytes, DEFAULT_CHARSET);
        if (str.startsWith(PREFIX))
        {
            return (T) deserializeV2(str);
        }
        return (T) deserializeLegacy(str);
    }

    /** 新格式：行首是类型全名，其余是纯 JSON */
    private Object deserializeV2(String str)
    {
        int split = str.indexOf('\n');
        String typeName = split < 0 ? str.substring(PREFIX.length()) : str.substring(PREFIX.length(), split);
        if (split < 0)
        {
            return null;
        }
        String json = str.substring(split + 1);
        try
        {
            // 集合/包装类型保持 fastjson2 的默认映射（数组→JSONArray、对象→JSONObject），
            // 业务类才按具体类型还原：DictUtils 这类代码是按 JSONArray 取缓存的，换成 ArrayList 会 ClassCastException
            if (clazz.equals(Object.class) && !typeName.startsWith(ALLOWED_TYPE_PREFIX[0]))
            {
                return JSON.parse(json);
            }
            Class<?> target = Object.class.equals(clazz) ? resolveClass(typeName) : clazz;
            if (target == null)
            {
                return JSON.parse(json);
            }
            return JSON.parseObject(json, target);
        }
        catch (Exception e)
        {
            throw serializeFailed(str, e);
        }
    }

    /** 旧格式（带 @type）兼容：改造前写入、还没过期的缓存 */
    private Object deserializeLegacy(String str)
    {
        Object typed = parseByRootType(str);
        if (typed != null)
        {
            return typed;
        }
        try
        {
            return JSON.parseObject(str, clazz, AUTO_TYPE_FILTER);
        }
        catch (Exception e)
        {
            String sanitized = stripNestedTypeInfo(str);
            if (sanitized.equals(str))
            {
                throw serializeFailed(str, e);
            }
            try
            {
                return JSON.parseObject(sanitized, clazz, AUTO_TYPE_FILTER);
            }
            catch (Exception retry)
            {
                if (log.isWarnEnabled())
                {
                    log.warn("Redis 反序列化失败，已移除嵌套 @type 后仍无法解析: {}", abbreviate(str), retry);
                }
                throw serializeFailed(str, retry);
            }
        }
    }

    /**
     * 按根节点 "@type" 还原具体类型后解析；未声明类型、类型不在白名单内或解析失败时返回 null，
     * 由调用方回退到原有的 Object 解析逻辑。
     */
    private Object parseByRootType(String json)
    {
        Matcher matcher = ROOT_TYPE_PATTERN.matcher(json);
        if (!matcher.find())
        {
            return null;
        }
        String typeName = matcher.group(1);
        if (!isAllowedType(typeName))
        {
            return null;
        }
        Class<?> rootType = resolveClass(typeName);
        if (rootType == null || rootType == clazz)
        {
            return null;
        }
        // 只有目标类型为 Object（RuoYi 里 RedisTemplate 的默认配置）时才需要靠 "@type" 还原类型
        if (!Object.class.equals(clazz))
        {
            return null;
        }
        try
        {
            return JSON.parseObject(json, rootType, AUTO_TYPE_FILTER);
        }
        catch (Exception e)
        {
            if (log.isDebugEnabled())
            {
                log.debug("按根节点 @type 解析失败，回退默认解析: {}", abbreviate(json), e);
            }
            return null;
        }
    }

    private Class<?> resolveClass(String typeName)
    {
        if (!isAllowedType(typeName))
        {
            return null;
        }
        try
        {
            return Class.forName(typeName, false, Thread.currentThread().getContextClassLoader());
        }
        catch (Throwable e)
        {
            return null;
        }
    }

    private static boolean isAllowedType(String typeName)
    {
        if (typeName == null || typeName.isEmpty())
        {
            return false;
        }
        for (String prefix : ALLOWED_TYPE_PREFIX)
        {
            if (typeName.startsWith(prefix))
            {
                return true;
            }
        }
        return false;
    }

    /** 保留根节点的 "@type"（用于确定反序列化目标类型），移除其余层级的 "@type" */
    private String stripNestedTypeInfo(String json)
    {
        if (json == null || json.indexOf("@type") < 0)
        {
            return json;
        }
        Matcher matcher = TYPE_PATTERN.matcher(json);
        StringBuilder sb = new StringBuilder(json.length());
        int last = 0;
        boolean rootKept = false;
        while (matcher.find())
        {
            if (!rootKept)
            {
                // 首个 "@type" 紧跟在根对象的 "{" 之后，属于根节点的类型信息，必须保留
                int brace = json.indexOf('{', 0);
                if (brace >= 0 && matcher.start() == brace + 1)
                {
                    rootKept = true;
                    continue;
                }
                rootKept = true;
            }
            sb.append(json, last, matcher.start());
            last = matcher.end();
        }
        if (last == 0)
        {
            return json;
        }
        sb.append(json, last, json.length());
        return sb.toString();
    }

    private SerializationException serializeFailed(String json, Exception cause)
    {
        return new SerializationException("Could not read JSON: " + abbrevMessage(cause == null ? null : cause.getMessage()) + " data=" + abbreviate(json), cause);
    }

    private static String abbrevMessage(String message)
    {
        if (message == null)
        {
            return "";
        }
        int idx = message.indexOf("fastjson-version");
        return idx > 0 ? message.substring(0, idx).trim() : message;
    }

    private static String abbreviate(String json)
    {
        if (json == null || json.length() <= 256)
        {
            return json;
        }
        return json.substring(0, 256) + "...(" + json.length() + " chars)";
    }
}