package hotelhub.service;

import java.time.*;
import java.util.*;
import hotelhub.model.*;
import hotelhub.state.BookingState;
import hotelhub.repository.*;
import hotelhub.pricing.*;
import hotelhub.notification.*;
import hotelhub.exception.*;

/** Coordinates business rules. SDKs and storage implementations are injected in Main. */
public final class BookingService {
    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final PaymentService payments;
    private final Map<BookingStatus, BookingState> states;
    private final Map<Membership, RefundPolicy> refunds;
    private final EventPublisher events;
    private final HousekeepingService housekeeping;
    private final Clock clock;
    private PricingPolicy pricing;
    public BookingService(BookingRepository bookings, RoomRepository rooms, PaymentService payments,
            Map<BookingStatus, BookingState> states, Map<Membership, RefundPolicy> refunds,
            EventPublisher events, HousekeepingService housekeeping, Clock clock, PricingPolicy pricing) {
        this.bookings = bookings; this.rooms = rooms; this.payments = payments;
        this.states = Map.copyOf(states); this.refunds = Map.copyOf(refunds);
        this.events = events; this.housekeeping = housekeeping; this.clock = clock; this.pricing = pricing;
    }
    public LocalDate today() { return LocalDate.now(clock); }
    public void usePricing(PricingPolicy policy) { pricing = Objects.requireNonNull(policy); }
    public String pricingName() { return pricing.name(); }
    public Booking find(long id) { return bookings.find(id); }
    public List<Booking> all() { return bookings.all(); }
    public List<Room> rooms() { return rooms.all(); }
    public Room room(int number) { return rooms.find(number); }
    public Booking create(BookingBuilder builder) {
        Booking booking = builder.build(bookings.nextId(), pricing, states.get(BookingStatus.PENDING));
        if (rooms.find(booking.room().number()) != booking.room()) {
            throw new ValidationException("Use a room from the hotel's room repository.");
        }
        ensureAvailable(booking);
        bookings.add(booking);
        events.publish(new BookingEvent(booking, null, booking.status(), "CREATE"));
        return booking;
    }
    private void ensureAvailable(Booking candidate) {
        if (!candidate.room().status().isBookable()) {
            throw new RoomNotAvailableException("Room " + candidate.room().number() + " is under maintenance.");
        }
        for (Booking existing : bookings.all()) {
            if (existing.id() != candidate.id() && existing.room().number() == candidate.room().number()
                    && existing.state().blocksDates() && existing.dates().overlaps(candidate.dates())) {
                throw new RoomNotAvailableException("Room " + candidate.room().number() + " is not available for these dates.");
            }
        }
    }
    private void move(Booking booking, BookingStatus next, String action) {
        BookingStatus before = booking.status();
        booking.moveTo(states.get(next));
        events.publish(new BookingEvent(booking, before, next, action));
    }
    public void pay(long id) {
        Booking booking = find(id);
        BookingStatus next = booking.state().pay();
        // No state changes until the external charge has succeeded.
        booking.recordPayment(payments.pay(booking));
        move(booking, next, "PAY");
    }
    public void checkIn(long id) {
        Booking booking = find(id);
        BookingStatus next = booking.state().checkIn();
        if (!today().equals(booking.dates().checkIn())) {
            throw new ValidationException("Check-in is only allowed on " + booking.dates().checkIn() + ". Today is " + today() + ".");
        }
        if (!booking.room().status().isReadyForCheckIn()) {
            throw new RoomNotAvailableException("Room is " + booking.room().status() + "; it must be AVAILABLE and clean for check-in.");
        }
        booking.room().changeStatus(RoomStatus.OCCUPIED);
        move(booking, next, "CHECK_IN");
    }
    public void checkOut(long id) {
        Booking booking = find(id);
        BookingStatus next = booking.state().checkOut();
        booking.room().changeStatus(RoomStatus.DIRTY);
        move(booking, next, "CHECK_OUT");
    }
    public void cancel(long id) {
        Booking booking = find(id);
        BookingStatus next = booking.state().cancel();
        Money refund = Money.of("0.00");
        if (booking.payment() != null) {
            refund = refunds.get(booking.guest().membership()).refund(booking, today());
            payments.refund(booking.payment(), refund);
        }
        booking.recordRefund(refund);
        move(booking, next, "CANCEL (refund " + refund + ")");
    }
    public void noShow(long id) {
        Booking booking = find(id);
        BookingStatus next = booking.state().noShow();
        if (today().isBefore(booking.dates().checkIn())) {
            throw new ValidationException("No-show is only allowed on or after the check-in date.");
        }
        move(booking, next, "NO_SHOW");
    }
    private void requireUndoState(Booking booking, BookingStatus expected) {
        if (booking.status() != expected) {
            throw new UndoNotAllowedException("Cannot undo: booking is now " + booking.status() + "; expected " + expected + ".");
        }
    }
    public void undoCreate(long id) {
        Booking booking = find(id);
        requireUndoState(booking, BookingStatus.PENDING);
        if (booking.payment() != null) throw new UndoNotAllowedException("Cannot undo creation after payment. Cancel the booking instead.");
        booking.state().cancel(); // only an unpaid pending booking can be removed
        move(booking, BookingStatus.CANCELLED, "UNDO_CREATE");
        bookings.remove(id);
    }
    public void restoreCreated(Booking booking) {
        ensureAvailable(booking);
        bookings.add(booking);
        move(booking, BookingStatus.PENDING, "REDO_CREATE");
    }
    public void undoCheckIn(long id) {
        Booking booking = find(id);
        requireUndoState(booking, BookingStatus.CHECKED_IN);
        if (booking.room().status() != RoomStatus.OCCUPIED) throw new UndoNotAllowedException("Room is no longer occupied by this stay.");
        booking.room().changeStatus(RoomStatus.AVAILABLE);
        move(booking, BookingStatus.CONFIRMED, "UNDO_CHECK_IN");
    }
    public void undoCheckOut(long id) {
        Booking booking = find(id);
        requireUndoState(booking, BookingStatus.CHECKED_OUT);
        if (booking.room().status() != RoomStatus.DIRTY) throw new UndoNotAllowedException("Cannot undo: the room was cleaned or changed.");
        if (!housekeeping.hasOpenTask(id)) throw new UndoNotAllowedException("Cannot undo: housekeeping has already completed the task.");
        booking.room().changeStatus(RoomStatus.OCCUPIED);
        move(booking, BookingStatus.CHECKED_IN, "UNDO_CHECK_OUT");
    }
    public void undoCancel(long id, BookingStatus previous) {
        Booking booking = find(id);
        if (booking.refunded().isPositive()) {
            throw new UndoNotAllowedException("Cannot undo cancellation: the refund has already been paid.");
        }
        requireUndoState(booking, BookingStatus.CANCELLED);
        ensureAvailable(booking);
        move(booking, previous, "UNDO_CANCEL");
    }
}
