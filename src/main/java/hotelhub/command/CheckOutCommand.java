package hotelhub.command;

import hotelhub.service.BookingService;

public final class CheckOutCommand implements Command {
    private final BookingService service;
    private final long id;
    public CheckOutCommand(BookingService service, long id) { this.service = service; this.id = id; }
    @Override public void execute() {
        service.checkOut(id);
    }
    @Override public void undo() { service.undoCheckOut(id); }
    @Override public String name() { return "CheckOut #" + id; }
}
