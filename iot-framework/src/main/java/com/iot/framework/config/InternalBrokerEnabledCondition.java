package com.iot.framework.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

public class InternalBrokerEnabledCondition implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String enabled = context.getEnvironment().getProperty("mqtt.enabled");
        String mode = context.getEnvironment().getProperty("mqtt.connection-mode", "internal");
        return "true".equalsIgnoreCase(enabled) && "internal".equalsIgnoreCase(mode);
    }
}
