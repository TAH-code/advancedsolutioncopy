package hotelhub.state;

import hotelhub.model.BookingStatus;

public final class PendingState extends BaseBookingState {
    @Override public BookingStatus status() { return BookingStatus.PENDING; }
    @Override public BookingStatus pay() { return BookingStatus.CONFIRMED; }
    @Override public BookingStatus cancel() { return BookingStatus.CANCELLED; }
    @Override public boolean blocksDates() { return true; }
    @Override public boolean countsForReport() { return false; }
}
