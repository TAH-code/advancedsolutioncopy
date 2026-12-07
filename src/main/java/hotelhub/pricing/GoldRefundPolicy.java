package hotelhub.pricing;

import java.time.LocalDate;
import hotelhub.model.*;

public final class GoldRefundPolicy implements RefundPolicy {
    @Override public Money refund(Booking booking, LocalDate today) { return booking.total(); }
}
