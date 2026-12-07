package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.Room;
import hotelhub.model.DateRange;

public interface PriceCalculator {
    BigDecimal calculate(Room room, DateRange dates);
}
