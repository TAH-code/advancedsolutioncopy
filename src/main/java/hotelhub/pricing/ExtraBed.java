package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.Room;
import hotelhub.model.DateRange;

public final class ExtraBed extends ExtraDecorator {
    public ExtraBed(PriceCalculator wrapped) { super(wrapped); }
    @Override public BigDecimal calculate(Room room, DateRange dates) {
        return wrapped.calculate(room, dates).add(new BigDecimal("15.00").multiply(BigDecimal.valueOf(dates.nights())));
    }
}
