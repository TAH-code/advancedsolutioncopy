package hotelhub.repository;

import java.util.*;
import hotelhub.model.Booking;
import hotelhub.exception.ValidationException;

public final class InMemoryBookingRepository implements BookingRepository {
    private final Map<Long, Booking> bookings = new LinkedHashMap<>();
    private long sequence = 1;
    @Override public long nextId() { return sequence++; }
    @Override public void add(Booking booking) {
        if (bookings.putIfAbsent(booking.id(), booking) != null) throw new ValidationException("Duplicate booking ID.");
    }
    @Override public Booking find(long id) {
        Booking booking = bookings.get(id);
        if (booking == null) throw new ValidationException("Booking not found: " + id);
        return booking;
    }
    @Override public void remove(long id) { find(id); bookings.remove(id); }
    @Override public List<Booking> all() { return List.copyOf(bookings.values()); }
}
