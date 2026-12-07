package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.Room;
import hotelhub.model.DateRange;

public final class LateCheckout extends ExtraDecorator {
    public LateCheckout(PriceCalculator wrapped) { super(wrapped); }
    @Override public BigDecimal calculate(Room room, DateRange dates) {
        return wrapped.calculate(room, dates).add(new BigDecimal("25.00"));
    }
}
