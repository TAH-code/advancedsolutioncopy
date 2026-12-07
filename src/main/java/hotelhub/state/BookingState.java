package hotelhub.state;

import hotelhub.model.BookingStatus;

public interface BookingState {
    BookingStatus status();
    BookingStatus pay();
    BookingStatus checkIn();
    BookingStatus checkOut();
    BookingStatus cancel();
    BookingStatus noShow();
    boolean blocksDates();
    boolean countsForReport();
}
