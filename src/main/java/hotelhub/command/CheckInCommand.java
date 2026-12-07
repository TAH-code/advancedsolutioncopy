package hotelhub.command;

import hotelhub.service.BookingService;

public final class CheckInCommand implements Command {
    private final BookingService service;
    private final long id;
    public CheckInCommand(BookingService service, long id) { this.service = service; this.id = id; }
    @Override public void execute() {
        service.checkIn(id);
    }
    @Override public void undo() { service.undoCheckIn(id); }
    @Override public String name() { return "CheckIn #" + id; }
}
