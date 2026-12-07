package hotelhub.state;

import hotelhub.model.BookingStatus;

public final class CheckedOutState extends BaseBookingState {
    @Override public BookingStatus status() { return BookingStatus.CHECKED_OUT; }

    @Override public boolean blocksDates() { return true; }
    @Override public boolean countsForReport() { return true; }
}
