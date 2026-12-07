package hotelhub.model;

import java.math.BigDecimal;

public final class SuiteRoom extends Room {
    public SuiteRoom(int number, RoomStatus status) { super(number, status); }
    @Override public String type() { return "SUITE"; }
    @Override public BigDecimal charges(long nights) {
        return new BigDecimal("180.00").multiply(BigDecimal.valueOf(nights)).add(new BigDecimal("25.00"));
    }
}
