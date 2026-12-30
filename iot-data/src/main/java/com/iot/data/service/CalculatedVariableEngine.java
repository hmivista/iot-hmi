package com.iot.data.service;

import com.iot.common.utils.ArithmeticExpression;
import com.iot.data.util.PrecisionFormatter;
import com.iot.device.domain.IotVarTplItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Evaluates calculated variables against the current values of one device. */
@Component
public class CalculatedVariableEngine
{
    private static final Logger log = LoggerFactory.getLogger(CalculatedVariableEngine.class);

    public List<DevicePointValue> calculate(Iterable<IotVarTplItem> items,
                                            Map<String, String> currentValues, Date timestamp)
    {
        Map<Long, IotVarTplItem> byId = new HashMap<>();
        List<IotVarTplItem> pending = new ArrayList<>();
        for (IotVarTplItem item : items)
        {
            byId.put(item.getVarItemId(), item);
            if ("CALC".equals(item.getVarType()))
            {
                pending.add(item);
            }
        }

        List<DevicePointValue> calculated = new ArrayList<>();
        Set<Long> completed = new HashSet<>();
        boolean progressed;
        do
        {
            progressed = false;
            for (IotVarTplItem item : pending)
            {
                if (completed.contains(item.getVarItemId()))
                {
                    continue;
                }
                try
                {
                    BigDecimal result = ArithmeticExpression.evaluate(item.getCalcExpression(), referenceId -> {
                        IotVarTplItem reference = byId.get(referenceId);
                        return reference == null ? null : parseDecimal(currentValues.get(reference.getDataIdentifier()));
                    });
                    String formatted = PrecisionFormatter.format(result, item.getNumberFormat());
                    DevicePointValue value = new DevicePointValue();
                    value.setDataIdentifier(item.getDataIdentifier());
                    value.setVarName(item.getVarName());
                    value.setRawValue(formatted);
                    value.setValueDouble(new BigDecimal(formatted).doubleValue());
                    value.setQuality("0");
                    value.setTs(timestamp);
                    calculated.add(value);
                    currentValues.put(item.getDataIdentifier(), formatted);
                    completed.add(item.getVarItemId());
                    progressed = true;
                }
                catch (Exception ignored)
                {
                    // A dependency can become available in a later pass.
                }
            }
        }
        while (progressed && completed.size() < pending.size());

        if (completed.size() < pending.size())
        {
            List<String> failed = new ArrayList<>();
            for (IotVarTplItem item : pending)
            {
                if (!completed.contains(item.getVarItemId()))
                {
                    failed.add(item.getDataIdentifier());
                }
            }
            log.warn("calculated variables skipped because dependencies are missing or invalid: {}", failed);
        }
        return calculated;
    }

    private BigDecimal parseDecimal(String raw)
    {
        if (raw == null || raw.trim().isEmpty())
        {
            return null;
        }
        try
        {
            return new BigDecimal(raw.trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}
