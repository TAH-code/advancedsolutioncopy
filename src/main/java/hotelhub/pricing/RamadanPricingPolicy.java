package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.*;

public final class RamadanPricingPolicy implements PricingPolicy {
    @Override public Money price(BigDecimal subtotal, Guest guest, DateRange dates) {
        return new Money(subtotal.multiply(new BigDecimal("0.85")).multiply(new BigDecimal("1.16")));
    }
    @Override public String name() { return "Ramadan Offer"; }
}
