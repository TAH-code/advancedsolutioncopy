package hotelhub.state;

import hotelhub.model.BookingStatus;

public final class ConfirmedState extends BaseBookingState {
    @Override public BookingStatus status() { return BookingStatus.CONFIRMED; }
    @Override public BookingStatus checkIn() { return BookingStatus.CHECKED_IN; }
    @Override public BookingStatus cancel() { return BookingStatus.CANCELLED; }
    @Override public BookingStatus noShow() { return BookingStatus.NO_SHOW; }
    @Override public boolean blocksDates() { return true; }
    @Override public boolean countsForReport() { return true; }
}
