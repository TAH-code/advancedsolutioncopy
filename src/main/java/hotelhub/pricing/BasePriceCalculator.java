package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.Room;
import hotelhub.model.DateRange;

public final class BasePriceCalculator implements PriceCalculator {
    @Override public BigDecimal calculate(Room room, DateRange dates) {
        return room.charges(dates.nights());
    }
}
