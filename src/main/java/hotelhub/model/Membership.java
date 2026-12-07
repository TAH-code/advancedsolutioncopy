package hotelhub.model;

import java.math.BigDecimal;

public enum Membership {
    REGULAR("1.00"), SILVER("0.95"), GOLD("0.90");
    private final BigDecimal multiplier;
    Membership(String multiplier) { this.multiplier = new BigDecimal(multiplier); }
    public BigDecimal multiplier() { return multiplier; }
}
