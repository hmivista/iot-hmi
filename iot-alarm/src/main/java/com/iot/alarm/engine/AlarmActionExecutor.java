package com.iot.alarm.engine;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.core.device.DeviceCommandGateway;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.utils.StringUtils;
import com.iot.device.domain.IotDevice;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.mapper.IotVarTplItemMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Executes configured trigger / recovery actions for an alarm rule.
 *
 * <p>Action failures are isolated and never roll back alarm state transitions.</p>
 */
@Component
public class AlarmActionExecutor
{
    private static final Logger log = LoggerFactory.getLogger(AlarmActionExecutor.class);

    /** Template cache TTL (ms); template edits take effect within this window. */
    private static final long TEMPLATE_CACHE_TTL_MS = 30_000L;

    @Autowired(required = false)
    private DeviceCommandGateway deviceCommandGateway;

    @Resource
    private IotVarTplItemMapper varTplItemMapper;

    private final Map<String, TemplateCacheEntry> templateCache = new ConcurrentHashMap<>();

    public void execute(String actionsJson, IotDevice device, Map<String, String> values)
    {
        if (StringUtils.isEmpty(actionsJson) || device == null || deviceCommandGateway == null)
        {
            return;
        }
        JSONArray actions;
        try
        {
            actions = JSON.parseArray(actionsJson);
        }
        catch (Exception e)
        {
            log.warn("invalid alarm actions json: deviceNo={}, reason={}", device.getDeviceNo(), e.getMessage());
            return;
        }
        if (actions == null || actions.isEmpty())
        {
            return;
        }
        for (int i = 0; i < actions.size(); i++)
        {
            JSONObject action = actions.getJSONObject(i);
            if (action == null)
            {
                continue;
            }
            try
            {
                executeOne(action, device, values);
            }
            catch (Exception e)
            {
                log.warn("alarm action failed: deviceId={}, type={}, reason={}",
                        device.getDeviceId(), action.getString("type"), e.getMessage());
            }
        }
    }

    private void executeOne(JSONObject action, IotDevice device, Map<String, String> values)
    {
        String type = action.getString("type");
        if (StringUtils.isEmpty(type))
        {
            return;
        }
        switch (type)
        {
            case "collect":
                collect(device, resolveIdentifier(action, "variable"));
                break;
            case "send":
                send(device, resolveIdentifier(action, "variable"), action.getString("value"));
                break;
            case "sendVar":
                sendVar(device, action, values);
                break;
            default:
                log.debug("unsupported alarm action type: {}", type);
        }
    }

    private void collect(IotDevice device, String dataIdentifier)
    {
        IotVarTplItem item = findItem(device, dataIdentifier);
        if (item == null)
        {
            return;
        }
        deviceCommandGateway.collect(device.getDeviceId(), item.getVarItemId());
    }

    private void send(IotDevice device, String dataIdentifier, String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return;
        }
        IotVarTplItem item = findItem(device, dataIdentifier);
        if (item == null)
        {
            return;
        }
        // INPUT: platform-side manual entry; DIRECT+RW: device write over MQTT
        if ("INPUT".equals(item.getVarType()))
        {
            deviceCommandGateway.input(device.getDeviceId(), item.getVarItemId(), value);
            return;
        }
        deviceCommandGateway.write(device.getDeviceId(), item.getVarItemId(), value);
    }

    private void sendVar(IotDevice device, JSONObject action, Map<String, String> values)
    {
        String sourceId = firstNonEmpty(action.getString("sourceVariable"), action.getString("variable"));
        String targetId = firstNonEmpty(action.getString("targetVariable"), action.getString("variable"));
        if (StringUtils.isEmpty(sourceId) || StringUtils.isEmpty(targetId) || values == null)
        {
            return;
        }
        String sourceValue = values.get(sourceId);
        if (sourceValue == null)
        {
            return;
        }
        String method = action.getString("valueMethod");
        String writeValue = transformValue(sourceValue, method);
        IotVarTplItem target = findItem(device, targetId);
        if (target == null)
        {
            return;
        }
        deviceCommandGateway.write(device.getDeviceId(), target.getVarItemId(), writeValue);
    }

    private String transformValue(String sourceValue, String method)
    {
        if (StringUtils.isEmpty(method) || "original".equals(method))
        {
            return sourceValue;
        }
        BigDecimal number;
        try
        {
            number = new BigDecimal(sourceValue.trim());
        }
        catch (Exception e)
        {
            return sourceValue;
        }
        if ("invert".equals(method))
        {
            return number.negate().toPlainString();
        }
        if ("double".equals(method))
        {
            return number.multiply(BigDecimal.valueOf(2)).toPlainString();
        }
        return sourceValue;
    }

    private IotVarTplItem findItem(IotDevice device, String dataIdentifier)
    {
        if (device == null || device.getVarTplId() == null || StringUtils.isEmpty(dataIdentifier))
        {
            return null;
        }
        long now = System.currentTimeMillis();
        String cacheKey = tenantCacheKey(device.getDeptNo(), device.getVarTplId());
        TemplateCacheEntry entry = templateCache.get(cacheKey);
        if (entry == null || now - entry.loadedAtMs >= TEMPLATE_CACHE_TTL_MS)
        {
            entry = new TemplateCacheEntry(loadTemplate(device.getVarTplId()), now);
            templateCache.put(cacheKey, entry);
        }
        return entry.items.get(dataIdentifier);
    }

    private String tenantCacheKey(String deviceDeptNo, Long varTplId)
    {
        String deptNo = TenantContext.getDeptNo();
        if (StringUtils.isEmpty(deptNo))
        {
            deptNo = deviceDeptNo;
        }
        return (StringUtils.isEmpty(deptNo) ? "_platform" : deptNo) + ":" + varTplId;
    }

    private Map<String, IotVarTplItem> loadTemplate(Long varTplId)
    {
        IotVarTplItem query = new IotVarTplItem();
        query.setVarTplId(varTplId);
        List<IotVarTplItem> list = varTplItemMapper.selectIotVarTplItemList(query);
        Map<String, IotVarTplItem> map = new ConcurrentHashMap<>();
        if (list != null)
        {
            for (IotVarTplItem item : list)
            {
                if (item != null && StringUtils.isNotEmpty(item.getDataIdentifier()))
                {
                    map.put(item.getDataIdentifier(), item);
                }
            }
        }
        return map;
    }

    private String resolveIdentifier(JSONObject action, String field)
    {
        return firstNonEmpty(action.getString(field), action.getString("dataIdentifier"));
    }

    private String firstNonEmpty(String a, String b)
    {
        if (StringUtils.isNotEmpty(a))
        {
            return a;
        }
        return b;
    }

    public void clearTemplateCache()
    {
        templateCache.clear();
    }

    private static final class TemplateCacheEntry
    {
        private final Map<String, IotVarTplItem> items;
        private final long loadedAtMs;

        private TemplateCacheEntry(Map<String, IotVarTplItem> items, long loadedAtMs)
        {
            this.items = items;
            this.loadedAtMs = loadedAtMs;
        }
    }
}
