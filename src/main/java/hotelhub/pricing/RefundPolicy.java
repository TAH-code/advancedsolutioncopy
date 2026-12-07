package hotelhub.pricing;

import java.time.LocalDate;
import hotelhub.model.Booking;
import hotelhub.model.Money;

public interface RefundPolicy { Money refund(Booking booking, LocalDate today); }
