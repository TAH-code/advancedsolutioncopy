package hotelhub.state;

import hotelhub.model.BookingStatus;

public final class CancelledState extends BaseBookingState {
    @Override public BookingStatus status() { return BookingStatus.CANCELLED; }

    @Override public boolean blocksDates() { return false; }
    @Override public boolean countsForReport() { return false; }
}
