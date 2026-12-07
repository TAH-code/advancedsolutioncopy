package hotelhub.command;

import hotelhub.model.*;
import hotelhub.service.BookingService;

public final class CancelBookingCommand implements Command {
    private final BookingService service;
    private final long id;
    private BookingStatus previous;
    public CancelBookingCommand(BookingService service, long id) { this.service = service; this.id = id; }
    @Override public void execute() {
        previous = service.find(id).status();
        service.cancel(id);
    }
    @Override public void undo() { service.undoCancel(id, previous); }
    @Override public String name() { return "Cancel booking #" + id; }
}
