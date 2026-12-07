package hotelhub.model;

import java.math.BigDecimal;

public final class DoubleRoom extends Room {
    public DoubleRoom(int number, RoomStatus status) { super(number, status); }
    @Override public String type() { return "DOUBLE"; }
    @Override public BigDecimal charges(long nights) {
        return new BigDecimal("90.00").multiply(BigDecimal.valueOf(nights)).add(new BigDecimal("0.00"));
    }
}
