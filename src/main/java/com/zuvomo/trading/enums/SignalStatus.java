package com.zuvomo.trading.enums;

public enum SignalStatus {
    OPEN,
    TARGET_HIT,
    STOPLOSS_HIT,
    EXPIRED;

    /**
     * Returns true if this status is terminal (no further transitions allowed).
     */
    public boolean isFinal() {
        return this == TARGET_HIT || this == STOPLOSS_HIT || this == EXPIRED;
    }
}
