package hotelhub.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import hotelhub.exception.ValidationException;

/** Half-open dates: check-in is included, check-out is excluded. */
public record DateRange(LocalDate checkIn, LocalDate checkOut) {
    public DateRange {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new ValidationException("Check-out must be after check-in.");
        }
    }
    public long nights() { return ChronoUnit.DAYS.between(checkIn, checkOut); }
    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }
    public long nightsIn(LocalDate start, LocalDate end) {
        LocalDate first = checkIn.isAfter(start) ? checkIn : start;
        LocalDate last = checkOut.isBefore(end) ? checkOut : end;
        return Math.max(0, ChronoUnit.DAYS.between(first, last));
    }
}
