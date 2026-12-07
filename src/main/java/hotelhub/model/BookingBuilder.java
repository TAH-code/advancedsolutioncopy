package hotelhub.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import hotelhub.exception.ValidationException;
import hotelhub.pricing.*;
import hotelhub.state.BookingState;

public final class BookingBuilder {
    private Guest guest;
    private Room room;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private boolean extraBed;
    private boolean airportPickup;
    private boolean lateCheckout;
    private String requests = "";
    public BookingBuilder guest(Guest guest) { this.guest = guest; return this; }
    public BookingBuilder room(Room room) { this.room = room; return this; }
    public BookingBuilder dates(LocalDate in, LocalDate out) { checkIn = in; checkOut = out; return this; }
    public BookingBuilder extraBed(boolean value) { extraBed = value; return this; }
    public BookingBuilder airportPickup(boolean value) { airportPickup = value; return this; }
    public BookingBuilder lateCheckout(boolean value) { lateCheckout = value; return this; }
    public BookingBuilder specialRequests(String value) { requests = value == null ? "" : value; return this; }
    public Booking build(long id, PricingPolicy policy, BookingState initialState) {
        if (id <= 0 || guest == null || room == null || policy == null || initialState == null) {
            throw new ValidationException("Booking needs a guest, room, dates and pricing policy.");
        }
        DateRange dates = new DateRange(checkIn, checkOut);
        PriceCalculator calculator = new BasePriceCalculator();
        List<String> extras = new ArrayList<>();
        if (extraBed) { calculator = new ExtraBed(calculator); extras.add("Extra bed"); }
        if (airportPickup) { calculator = new AirportPickup(calculator); extras.add("Airport pickup"); }
        if (lateCheckout) { calculator = new LateCheckout(calculator); extras.add("Late checkout"); }
        Money total = policy.price(calculator.calculate(room, dates), guest, dates);
        return new Booking(id, guest, room, dates, extras, requests, total, policy.name(), initialState);
    }
}
