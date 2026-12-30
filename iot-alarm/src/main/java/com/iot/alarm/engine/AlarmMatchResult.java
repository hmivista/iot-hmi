package com.iot.alarm.engine;

/**
 * Result of evaluating alarm conditions against a realtime snapshot.
 */
public enum AlarmMatchResult
{
    /** Conditions are satisfied �� candidate for alarm edge. */
    MATCHED,

    /** Conditions are clearly not satisfied �� candidate for recovery edge. */
    NOT_MATCHED,

    /**
     * Conditions cannot be decided yet (missing values / incomplete config).
     * Keep the current alarm edge state unchanged.
     */
    INCONCLUSIVE
}
