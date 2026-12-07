package hotelhub.state;

import hotelhub.model.BookingStatus;

public final class NoShowState extends BaseBookingState {
    @Override public BookingStatus status() { return BookingStatus.NO_SHOW; }

    @Override public boolean blocksDates() { return false; }
    @Override public boolean countsForReport() { return false; }
}
