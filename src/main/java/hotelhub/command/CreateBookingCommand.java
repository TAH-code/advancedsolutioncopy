package hotelhub.command;

import hotelhub.model.*;
import hotelhub.service.BookingService;

public final class CreateBookingCommand implements Command {
    private final BookingService service;
    private final BookingBuilder builder;
    private Booking booking;
    public CreateBookingCommand(BookingService service, BookingBuilder builder) { this.service = service; this.builder = builder; }
    @Override public void execute() {
        if (booking == null) booking = service.create(builder);
        else service.restoreCreated(booking);
    }
    @Override public void undo() { service.undoCreate(booking.id()); }
    public Booking booking() { return booking; }
    @Override public String name() { return "Create booking"; }
}
