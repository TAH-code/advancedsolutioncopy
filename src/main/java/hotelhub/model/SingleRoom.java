package hotelhub.model;

import java.math.BigDecimal;

public final class SingleRoom extends Room {
    public SingleRoom(int number, RoomStatus status) { super(number, status); }
    @Override public String type() { return "SINGLE"; }
    @Override public BigDecimal charges(long nights) {
        return new BigDecimal("50.00").multiply(BigDecimal.valueOf(nights)).add(new BigDecimal("0.00"));
    }
}
