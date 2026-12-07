package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.Room;
import hotelhub.model.DateRange;

public final class AirportPickup extends ExtraDecorator {
    public AirportPickup(PriceCalculator wrapped) { super(wrapped); }
    @Override public BigDecimal calculate(Room room, DateRange dates) {
        return wrapped.calculate(room, dates).add(new BigDecimal("20.00"));
    }
}
