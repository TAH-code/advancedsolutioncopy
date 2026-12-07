package hotelhub.pricing;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import hotelhub.model.*;

public final class StandardRefundPolicy implements RefundPolicy {
    @Override public Money refund(Booking booking, LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, booking.dates().checkIn());
        BigDecimal fraction = BigDecimal.ZERO;
        if (days >= 7) fraction = BigDecimal.ONE;
        else if (days >= 2) fraction = new BigDecimal("0.50");
        return new Money(booking.total().amount().multiply(fraction));
    }
}
