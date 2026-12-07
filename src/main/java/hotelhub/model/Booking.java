package hotelhub.model;

import java.util.List;
import java.util.Objects;
import hotelhub.payment.PaymentReceipt;
import hotelhub.state.BookingState;

public final class Booking {
    private final long id;
    private final Guest guest;
    private final Room room;
    private final DateRange dates;
    private final List<String> extras;
    private final String specialRequests;
    private final Money total;
    private final String pricingPolicy;
    private BookingState state;
    private PaymentReceipt payment;
    private Money refunded = Money.of("0.00");
    Booking(long id, Guest guest, Room room, DateRange dates, List<String> extras,
            String requests, Money total, String policy, BookingState state) {
        this.id = id; this.guest = guest; this.room = room; this.dates = dates;
        this.extras = List.copyOf(extras); this.specialRequests = requests;
        this.total = total; this.pricingPolicy = policy; this.state = state;
    }
    public long id() { return id; }
    public Guest guest() { return guest; }
    public Room room() { return room; }
    public DateRange dates() { return dates; }
    public List<String> extras() { return extras; }
    public String specialRequests() { return specialRequests; }
    public Money total() { return total; }
    public String pricingPolicy() { return pricingPolicy; }
    public BookingState state() { return state; }
    public BookingStatus status() { return state.status(); }
    public PaymentReceipt payment() { return payment; }
    public Money refunded() { return refunded; }
    public void moveTo(BookingState state) { this.state = Objects.requireNonNull(state); }
    public void recordPayment(PaymentReceipt payment) { this.payment = Objects.requireNonNull(payment); }
    public void recordRefund(Money refunded) { this.refunded = Objects.requireNonNull(refunded); }
    @Override public String toString() {
        return "#" + id + " | " + guest.name() + " | room " + room.number() + " | " + dates.checkIn()
                + " to " + dates.checkOut() + " | " + status() + " | USD " + total;
    }
}
