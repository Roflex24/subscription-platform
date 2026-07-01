package com.example.subscription.enums;

import java.math.BigDecimal;

public enum SubscriptionType {
    BASIC("Basic", new BigDecimal("100.00")),
    PRO("PRO", new BigDecimal("200.00"));

    private final String displayName;
    private final BigDecimal price;

    SubscriptionType(String displayName, BigDecimal price) {
        this.displayName = displayName;
        this.price = price;
    }

    public String getDisplayName() {
        return displayName;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
