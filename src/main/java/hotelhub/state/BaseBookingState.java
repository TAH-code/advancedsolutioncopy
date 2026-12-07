package hotelhub.state;

import hotelhub.model.BookingStatus;
import hotelhub.exception.InvalidStateTransitionException;

public abstract class BaseBookingState implements BookingState {
    private BookingStatus reject(String action) {
        throw new InvalidStateTransitionException("Cannot " + action + " a " + status() + " booking.");
    }
    @Override public BookingStatus pay() { return reject("pay"); }
    @Override public BookingStatus checkIn() { return reject("check in"); }
    @Override public BookingStatus checkOut() { return reject("check out"); }
    @Override public BookingStatus cancel() { return reject("cancel"); }
    @Override public BookingStatus noShow() { return reject("mark no-show for"); }
    @Override public boolean blocksDates() { return false; }
    @Override public boolean countsForReport() { return false; }
}
