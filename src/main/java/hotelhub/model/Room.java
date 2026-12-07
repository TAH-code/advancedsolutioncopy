package hotelhub.model;

import java.math.BigDecimal;
import java.util.Objects;
import hotelhub.exception.ValidationException;

public abstract class Room {
    private final int number;
    private RoomStatus status;
    protected Room(int number, RoomStatus status) {
        if (number <= 0) throw new ValidationException("Room number must be positive.");
        this.number = number;
        this.status = Objects.requireNonNull(status);
    }
    public int number() { return number; }
    public RoomStatus status() { return status; }
    public void changeStatus(RoomStatus status) {
        this.status = Objects.requireNonNull(status);
    }
    public abstract String type();
    public abstract BigDecimal charges(long nights);
    @Override public String toString() { return number + " | " + type() + " | " + status; }
}
