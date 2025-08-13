package com.ffelo.api.model;

import java.math.BigDecimal;

public enum PlayerPosition {
    QB("Quarterback", new BigDecimal("1400.00")),
    RB("Running Back", new BigDecimal("1450.00")),
    WR("Wide Receiver", new BigDecimal("1500.00")),
    TE("Tight End", new BigDecimal("1350.00")),
    K("Kicker", new BigDecimal("1300.00")),
    DST("Defense/Special Teams", new BigDecimal("1400.00"));
    
    private final String fullName;
    private final BigDecimal defaultEloRating;
    
    PlayerPosition(String fullName, BigDecimal defaultEloRating) {
        this.fullName = fullName;
        this.defaultEloRating = defaultEloRating;
    }
    
    public String getFullName() {
        return fullName;
    }
    
    public BigDecimal getDefaultEloRating() {
        return defaultEloRating;
    }
}