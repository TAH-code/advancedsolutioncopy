package hotelhub.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** A finished monetary value. Pricing calculations round only when creating Money. */
public final class Money {
    private final BigDecimal amount;
    public Money(BigDecimal amount) {
        this.amount = Objects.requireNonNull(amount).setScale(2, RoundingMode.HALF_UP);
    }
    public static Money of(String amount) { return new Money(new BigDecimal(amount)); }
    public BigDecimal amount() { return amount; }
    public Money add(Money other) { return new Money(amount.add(other.amount)); }
    public Money subtract(Money other) { return new Money(amount.subtract(other.amount)); }
    public boolean isPositive() { return amount.signum() > 0; }
    @Override public String toString() { return amount.toPlainString(); }
    @Override public boolean equals(Object other) {
        return other != null && other.getClass() == Money.class && amount.equals(((Money) other).amount);
    }
    @Override public int hashCode() { return amount.hashCode(); }
}
