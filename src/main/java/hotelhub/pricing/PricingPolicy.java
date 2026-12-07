package hotelhub.pricing;

import java.math.BigDecimal;
import hotelhub.model.*;

public interface PricingPolicy {
    Money price(BigDecimal subtotal, Guest guest, DateRange dates);
    String name();
}
