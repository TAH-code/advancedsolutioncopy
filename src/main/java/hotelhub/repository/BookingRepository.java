package hotelhub.repository;

import java.util.List;
import hotelhub.model.Booking;

public interface BookingRepository {
    long nextId();
    void add(Booking booking);
    Booking find(long id);
    void remove(long id);
    List<Booking> all();
}
