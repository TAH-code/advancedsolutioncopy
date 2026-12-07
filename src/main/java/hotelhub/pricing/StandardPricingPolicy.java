package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.*;

public final class StandardPricingPolicy implements PricingPolicy {
    @Override public Money price(BigDecimal subtotal, Guest guest, DateRange dates) {
        BigDecimal running = subtotal;
        int month = dates.checkIn().getMonthValue();
        if (month == 7 || month == 8) running = running.multiply(new BigDecimal("1.20"));
        if (dates.nights() >= 7) running = running.multiply(new BigDecimal("0.90"));
        running = running.multiply(guest.membership().multiplier());
        return new Money(running.multiply(new BigDecimal("1.16")));
    }
    @Override public String name() { return "Standard"; }
}
