package com.iot.data.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.core.mqtt.DeviceRealtimeUpdateListener;
import com.iot.common.core.mqtt.DeviceUplinkDataHandler;
import com.iot.common.core.mqtt.MqttPublisher;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.utils.DateUtils;
import com.iot.data.config.IotStorageProperties;
import com.iot.data.config.RealtimePushProperties;
import com.iot.data.util.PrecisionFormatter;
import com.iot.device.constant.IotDeviceStatus;
import com.iot.device.domain.IotDevice;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.mapper.IotDeviceMapper;
import com.iot.device.mapper.IotVarTplItemMapper;
import com.iot.parser.DeviceUplinkValueParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Parses device uplink payloads, matches them to the device's variable template,
 * then dispatches to the realtime store (latest value) and the history store
 * (time-series). Storage into history honours each variable's storage strategy.
 *
 * <p>Hot-path caches (device identity, template items, INTERVAL last-write) keep
 * per-message DB work bounded under high uplink rates.
 *
 * <p>Supported payload formats:</p>
 * <ul>
 *   <li>flat object: {@code {"identifier": value, ...}}</li>
 *   <li>legacy array: {@code [{"id":"identifier","value":"..."}, ...]}</li>
 * </ul>
 *
 * <p>The map key of the payload is matched against {@code data_identifier}.</p>
 *
 * @author iot
 */
@Component
public class DeviceDataDispatcher implements DeviceUplinkDataHandler
{
    private static final Logger log = LoggerFactory.getLogger(DeviceDataDispatcher.class);

    /** template item cache TTL (ms) */
    private static final long TEMPLATE_CACHE_TTL_MS = 30_000L;

    /** device identity cache TTL (ms); avoids a multi-table JOIN on every uplink */
    private static final long DEVICE_CACHE_TTL_MS = 30_000L;

    @Resource
    private IotDeviceMapper deviceMapper;

    @Resource
    private IotVarTplItemMapper varTplItemMapper;

    @Resource
    private RealtimeStore realtimeStore;

    @Resource
    private HistoryStore historyStore;

    @Resource
    private CalculatedVariableEngine calculatedVariableEngine;

    @Resource
    private IotStorageProperties storageProperties;

    @Resource
    private RealtimePushProperties realtimePushProperties;

    @Autowired(required = false)
    private MqttPublisher mqttPublisher;

    @Autowired(required = false)
    private List<DeviceRealtimeUpdateListener> realtimeUpdateListeners;

    /** varTplId -> cached template items (identifier -> item)，key 已带组织前缀 */
    private final Map<String, TemplateCache> templateCache = new ConcurrentHashMap<>();

    /** deptNo:deviceNo -> cached device row used by the uplink hot path */
    private final Map<String, DeviceCache> deviceCache = new ConcurrentHashMap<>();

    /**
     * Last history write timestamp for INTERVAL mode (deviceNo|identifier -> epoch ms).
     * Avoids N+1 {@code select max(ts)} queries on every uplink.
     */
    private final Map<String, Long> lastHistoryWriteMs = new ConcurrentHashMap<>();

    private final DeviceUplinkValueParser uplinkValueParser = new DeviceUplinkValueParser();

    @Override
    public void handle(String deviceNo, String payload, long timestamp)
    {
        if (payload == null || payload.trim().isEmpty())
        {
            return;
        }

        IotDevice device = resolveDevice(deviceNo);
        if (device == null)
        {
            log.warn("uplink for unknown device: deviceNo={}", deviceNo);
            return;
        }
        if (IotDeviceStatus.isDisabled(device.getDisable()))
        {
            // 在解析和存储前统一短路，确保实时库、Redis、历史库及实时推送均不更新。
            log.debug("uplink ignored for disabled device: deviceId={}, deviceNo={}",
                    device.getDeviceId(), deviceNo);
            return;
        }
        Long deviceId = device.getDeviceId();
        if (device.getVarTplId() == null)
        {
            log.warn("device has no variable template, skip storage: deviceId={}, deviceNo={}", deviceId, deviceNo);
            return;
        }

        Map<String, IotVarTplItem> items = loadTemplateItems(device.getVarTplId());
        if (items.isEmpty())
        {
            log.warn("variable template has no items, skip storage: varTplId={}", device.getVarTplId());
            return;
        }

        Date ts = new Date(timestamp);
        List<DevicePointValue> directValues = parsePayload(payload, ts, items);
        if (directValues.isEmpty())
        {
            log.debug("no matched direct variables in payload: deviceNo={}", deviceNo);
            return;
        }

        // Read previous values before updating so CHANGE history mode sees the old value.
        Map<String, String> oldValues = realtimeStore.getRawValues(deviceId);
        Map<String, String> currentValues = new HashMap<>(oldValues);
        for (DevicePointValue value : directValues)
        {
            currentValues.put(value.getDataIdentifier(), value.getRawValue());
        }

        List<DevicePointValue> allValues = new ArrayList<>(directValues);
        allValues.addAll(calculatedVariableEngine.calculate(items.values(), currentValues, ts));
        // Listeners evaluate the post-calculation snapshot, so rules can safely
        // reference either direct or calculated variables from this report.
        for (DevicePointValue value : allValues)
        {
            currentValues.put(value.getDataIdentifier(), value.getRawValue());
        }

        // Every accepted MQTT report updates realtime storage and is pushed to the UI,
        // regardless of the history storage policy.
        if (!realtimeStore.save(deviceId, allValues))
        {
            log.warn("realtime persistence failed, skip push/history/alarm: deviceId={}, deviceNo={}",
                    deviceId, deviceNo);
            return;
        }
        publishRealtime(deviceNo, allValues);
        notifyRealtimeListeners(deviceNo, deviceId, currentValues, ts);

        List<DevicePointValue> history = new ArrayList<>(allValues.size());
        for (DevicePointValue value : allValues)
        {
            IotVarTplItem item = items.get(value.getDataIdentifier());
            if (shouldStoreHistory(item, value, oldValues, deviceNo, deviceId, timestamp))
            {
                history.add(value);
            }
        }
        if (!history.isEmpty())
        {
            historyStore.save(deviceNo, deviceId, history);
            rememberHistoryWrites(deviceNo, history);
        }
    }

    private void notifyRealtimeListeners(String deviceNo, Long deviceId,
            Map<String, String> values, Date timestamp)
    {
        if (realtimeUpdateListeners == null || realtimeUpdateListeners.isEmpty() || values == null || values.isEmpty())
        {
            return;
        }
        Map<String, String> snapshot = Collections.unmodifiableMap(new HashMap<>(values));
        for (DeviceRealtimeUpdateListener listener : realtimeUpdateListeners)
        {
            if (listener == null)
            {
                continue;
            }
            try
            {
                listener.onRealtimeUpdated(deviceNo, deviceId, snapshot, timestamp);
            }
            catch (Exception e)
            {
                log.warn("realtime update listener failed: deviceNo={}, listener={}, reason={}",
                        deviceNo, listener.getClass().getSimpleName(), e.getMessage());
            }
        }
    }

    private void publishRealtime(String deviceNo, List<DevicePointValue> values)
    {
        if (!realtimePushProperties.isEnabled() || mqttPublisher == null || values.isEmpty())
        {
            return;
        }
        try
        {
            List<Map<String, Object>> body = new ArrayList<>(values.size());
            for (DevicePointValue v : values)
            {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("dataIdentifier", v.getDataIdentifier());
                item.put("varName", v.getVarName());
                item.put("varUnit", v.getVarUnit());
                item.put("varType", v.getVarType());
                // NUMBER 类型的 rawValue 已由 PrecisionFormatter 按变量模板 number_format 格式化，
                // 推送出去就是最终展示文本；组态/详情页不要再各自做舍入，否则两端精度会不一致。
                item.put("currentValue", v.getRawValue());
                item.put("quality", v.getQuality());
                item.put("updateTime", v.getTs() == null ? null : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, v.getTs()));
                body.add(item);
            }
            String topic = realtimePushProperties.buildTopic(requireDeptNo(), deviceNo);
            mqttPublisher.publish(topic, JSON.toJSONString(body),
                    realtimePushProperties.getQos(), realtimePushProperties.isRetained());
        }
        catch (Exception e)
        {
            // never let push failures affect ingestion/storage
            log.warn("publish realtime push failed: deviceNo={}, reason={}", deviceNo, e.getMessage());
        }
    }

    private List<DevicePointValue> parsePayload(String payload, Date ts, Map<String, IotVarTplItem> items)
    {
        List<DevicePointValue> values = new ArrayList<>();
        try
        {
            Map<String, Object> parsedValues = uplinkValueParser.parse(payload);
            for (Map.Entry<String, Object> entry : parsedValues.entrySet())
            {
                addValue(values, entry.getKey(), entry.getValue(), ts, items);
            }
        }
        catch (Exception e)
        {
            log.warn("parse payload failed: reason={}, payload={}", e.getMessage(), abbreviate(payload));
        }
        return values;
    }

    private void addValue(List<DevicePointValue> values, String identifier, Object rawObj, Date ts,
                          Map<String, IotVarTplItem> items)
    {
        if (identifier == null)
        {
            return;
        }
        IotVarTplItem item = items.get(identifier);
        if (item == null || !"DIRECT".equals(item.getVarType()))
        {
            // Unknown, calculated, and manual-input variables cannot be written by uplink payloads.
            return;
        }
        DevicePointValue value = buildDirectValue(item, rawObj, ts);
        if (value != null)
        {
            values.add(value);
        }
    }

    private DevicePointValue buildDirectValue(IotVarTplItem item, Object rawObject, Date timestamp)
    {
        String raw = rawObject == null ? null : String.valueOf(rawObject);
        // 变量类型/单位来自变量模板，随值一起向下游（实时表、MQTT 推送）透传，
        // 前端据此显示单位和开关/枚举语义，避免各端各自猜类型。
        String dataType = item.getDataType() == null ? inferDataType(item.getDataFormat()) : item.getDataType();
        DevicePointValue value = new DevicePointValue();
        value.setDataIdentifier(item.getDataIdentifier());
        value.setVarName(item.getVarName());
        value.setVarUnit(item.getVarUnit());
        value.setVarType(dataType);
        value.setTs(timestamp);
        value.setQuality("0");

        if ("NUMBER".equals(dataType))
        {
            BigDecimal number = parseDecimal(raw);
            if (number == null)
            {
                value.setRawValue(raw);
                value.setValueText(raw);
                value.setQuality("1");
                return value;
            }
            String formatted = PrecisionFormatter.format(number, item.getNumberFormat());
            value.setRawValue(formatted);
            value.setValueDouble(new BigDecimal(formatted).doubleValue());
            return value;
        }

        value.setRawValue(raw);
        value.setValueText(raw);
        if ("SWITCH".equals(dataType) && !isValidSwitchValue(item, raw))
        {
            value.setQuality("1");
        }
        else if ("ENUM".equals(dataType) && !isValidEnumValue(item, raw))
        {
            value.setQuality("1");
        }
        return value;
    }

    private boolean shouldStoreHistory(IotVarTplItem item, DevicePointValue value,
                                       Map<String, String> oldValues, String deviceNo,
                                       Long deviceId, long timestamp)
    {
        if (item == null)
        {
            return false;
        }
        String mode = historyMode(item);
        if ("ALL".equals(mode))
        {
            return true;
        }
        if ("CHANGE".equals(mode))
        {
            String old = oldValues.get(value.getDataIdentifier());
            return old == null || !old.equals(value.getRawValue());
        }
        if ("INTERVAL".equals(mode))
        {
            long intervalSeconds = item.getStorageIntervalSeconds() == null
                    ? (item.getStorageInterval() == null ? 0L : item.getStorageInterval() * 60L)
                    : item.getStorageIntervalSeconds();
            if (intervalSeconds <= 0)
            {
                return false;
            }
            long lastTimestamp = resolveLastHistoryWriteMs(deviceNo, value.getDataIdentifier());
            return timestamp - lastTimestamp >= intervalSeconds * 1000L;
        }
        return storageProperties.getHistory().isDefaultStoreAll();
    }

    private String historyMode(IotVarTplItem item)
    {
        if ("CALC".equals(item.getVarType()) && item.getCalcStorageMode() != null)
        {
            return item.getCalcStorageMode();
        }
        if (item.getStorageMode() != null)
        {
            return item.getStorageMode();
        }
        if ("1".equals(item.getStorageAll())) return "ALL";
        if ("1".equals(item.getStorageTimed())) return "INTERVAL";
        if ("1".equals(item.getStorageChange())) return "CHANGE";
        return null;
    }

    private String inferDataType(String dataFormat)
    {
        if ("STRING".equals(dataFormat)) return "TEXT";
        if ("BOOL".equals(dataFormat)) return "SWITCH";
        return "NUMBER";
    }

    private boolean isValidSwitchValue(IotVarTplItem item, String raw)
    {
        if (raw == null) return false;
        String mode = item.getSwitchValueMode();
        if ("NUMBER".equals(mode)) return "1".equals(raw) || "0".equals(raw);
        if ("ON_OFF".equals(mode)) return "ON".equals(raw) || "OFF".equals(raw);
        return "true".equalsIgnoreCase(raw) || "false".equalsIgnoreCase(raw);
    }

    private boolean isValidEnumValue(IotVarTplItem item, String raw)
    {
        if (raw == null || item.getEnumOptions() == null) return false;
        try
        {
            JSONArray options = JSON.parseArray(item.getEnumOptions());
            for (int i = 0; i < options.size(); i++)
            {
                JSONObject option = options.getJSONObject(i);
                if (option != null && raw.equals(option.getString("value")))
                {
                    return true;
                }
            }
        }
        catch (Exception ignored)
        {
            return false;
        }
        return false;
    }

    private BigDecimal parseDecimal(String raw)
    {
        if (raw == null || raw.trim().isEmpty()) return null;
        try
        {
            return new BigDecimal(raw.trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private IotDevice resolveDevice(String deviceNo)
    {
        String deptNo = requireDeptNo();
        String cacheKey = deptNo + ":" + deviceNo;
        long now = System.currentTimeMillis();
        DeviceCache cached = deviceCache.get(cacheKey);
        if (cached != null && now - cached.loadedAt < DEVICE_CACHE_TTL_MS)
        {
            return cached.device;
        }
        IotDevice device = deviceMapper.selectIotDeviceByDeviceNo(deviceNo);
        if (device != null)
        {
            deviceCache.put(cacheKey, new DeviceCache(device, now));
        }
        else
        {
            deviceCache.remove(cacheKey);
        }
        return device;
    }

    private long resolveLastHistoryWriteMs(String deviceNo, String dataIdentifier)
    {
        String key = historyWriteKey(deviceNo, dataIdentifier);
        Long cached = lastHistoryWriteMs.get(key);
        if (cached != null)
        {
            return cached;
        }
        Date latest = historyStore.findLatestTimestamp(deviceNo, dataIdentifier);
        long lastTimestamp = latest == null ? 0L : latest.getTime();
        if (lastTimestamp > 0L)
        {
            lastHistoryWriteMs.put(key, lastTimestamp);
        }
        return lastTimestamp;
    }

    private void rememberHistoryWrites(String deviceNo, List<DevicePointValue> history)
    {
        for (DevicePointValue value : history)
        {
            if (value == null || value.getDataIdentifier() == null || value.getTs() == null)
            {
                continue;
            }
            lastHistoryWriteMs.put(historyWriteKey(deviceNo, value.getDataIdentifier()), value.getTs().getTime());
        }
    }

    private static String historyWriteKey(String deviceNo, String dataIdentifier)
    {
        return requireDeptNo() + "|" + deviceNo + "|" + dataIdentifier;
    }

    /** 上行线程必须显式携带组织，缺失时宁可失败也不能写入默认库。 */
    private static String requireDeptNo()
    {
        String deptNo = TenantContext.getDeptNo();
        if (deptNo == null || deptNo.trim().isEmpty())
        {
            throw new IllegalStateException("设备上行处理缺少租户上下文");
        }
        return deptNo;
    }

    /** Invalidate device identity cache after device CRUD so disable/template changes apply quickly. */
    public void invalidateDeviceCache()
    {
        deviceCache.clear();
    }

    public void invalidateDeviceCache(String deviceNo)
    {
        if (deviceNo == null)
        {
            return;
        }
        String deptNo = TenantContext.getDeptNo();
        if (deptNo != null)
        {
            deviceCache.remove(deptNo + ":" + deviceNo);
            return;
        }
        // 无租户上下文（平台侧维护）时按后缀清理，避免误删其他组织同编号设备。
        deviceCache.keySet().removeIf(key -> key.endsWith(":" + deviceNo));
    }

    private Map<String, IotVarTplItem> loadTemplateItems(Long varTplId)
    {
        String cacheKey = requireDeptNo() + ":" + varTplId;
        TemplateCache cache = templateCache.get(cacheKey);
        long now = System.currentTimeMillis();
        if (cache != null && now - cache.loadedAt < TEMPLATE_CACHE_TTL_MS)
        {
            return cache.items;
        }
        IotVarTplItem query = new IotVarTplItem();
        query.setVarTplId(varTplId);
        List<IotVarTplItem> list = varTplItemMapper.selectIotVarTplItemList(query);
        Map<String, IotVarTplItem> map = new HashMap<>();
        for (IotVarTplItem item : list)
        {
            if ("1".equals(item.getDisable()))
            {
                continue;
            }
            if (item.getDataIdentifier() != null)
            {
                map.put(item.getDataIdentifier(), item);
            }
        }
        templateCache.put(cacheKey, new TemplateCache(map, now));
        return map;
    }

    private String abbreviate(String text)
    {
        if (text == null)
        {
            return null;
        }
        return text.length() <= 200 ? text : text.substring(0, 200) + "...";
    }

    private static final class DeviceCache
    {
        private final IotDevice device;
        private final long loadedAt;

        private DeviceCache(IotDevice device, long loadedAt)
        {
            this.device = device;
            this.loadedAt = loadedAt;
        }
    }

    private static final class TemplateCache
    {
        private final Map<String, IotVarTplItem> items;
        private final long loadedAt;

        private TemplateCache(Map<String, IotVarTplItem> items, long loadedAt)
        {
            this.items = items;
            this.loadedAt = loadedAt;
        }
    }
}
