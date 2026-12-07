package hotelhub.ui;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.function.Function;
import hotelhub.HotelApplication;
import hotelhub.model.*;
import hotelhub.command.*;
import hotelhub.exception.*;

/** Each Appendix A result is calculated by the real services, then compared with its expectation. */
public final class AcceptanceScenarios {
    private final Function<LocalDate, HotelApplication> fixtures;
    private final PrintStream out;
    private int passed;
    private int failed;
    public AcceptanceScenarios(Function<LocalDate, HotelApplication> fixtures, PrintStream out) {
        this.fixtures = fixtures; this.out = out;
    }
    private LocalDate date(String value) { return LocalDate.parse("2026-" + value); }
    private HotelApplication hotel(String today) { return fixtures.apply(date(today)); }
    private Guest guest(Membership membership, String phone) {
        return new Guest("Ahmad", new Email("ahmad@mail.com"), phone, membership);
    }
    private BookingBuilder builder(HotelApplication app, int room, String in, int nights, Membership member) {
        LocalDate start = date(in);
        return new BookingBuilder().guest(guest(member, "0599000000")).room(app.bookings().room(room))
                .dates(start, start.plusDays(nights));
    }
    private Booking create(HotelApplication app, BookingBuilder builder) {
        CreateBookingCommand command = new CreateBookingCommand(app.bookings(), builder);
        app.history().execute(command); return command.booking();
    }
    private void check(String id, Object expected, Object actual) {
        boolean ok = expected.equals(actual);
        if (ok) passed++; else failed++;
        out.println((ok ? "PASS " : "FAIL ") + id + " | expected: " + expected + " | actual: " + actual);
    }
    private String rejected(Runnable operation, Class<? extends HotelException> type) {
        try { operation.run(); return "NOT REJECTED"; }
        catch (HotelException e) {
            out.println("  Message: " + e.getMessage());
            return e.getClass().equals(type) ? "Rejected" : "Wrong error: " + e.getClass().getSimpleName();
        }
    }
    private Booking p1(HotelApplication app) { return create(app, builder(app, 101, "03-10", 3, Membership.REGULAR)); }
    private Booking p3(HotelApplication app) {
        return create(app, builder(app, 301, "07-01", 8, Membership.GOLD).airportPickup(true).lateCheckout(true));
    }
    public boolean run() {
        passed = 0; failed = 0;
        out.println("\nHotelHub - Appendix A (fixed dates in 2026; isolated hotel data)");
        try { pricingAndPayments(); refunds(); lifecycleAndUndo(); }
        catch (RuntimeException e) { failed++; out.println("FAIL unexpected error: " + e); }
        out.println("Acceptance result: " + passed + " passed, " + failed + " failed.");
        return failed == 0 && passed == 24;
    }
    private void pricingAndPayments() {
        HotelApplication app = hotel("03-01");
        Booking p1 = p1(app); check("P1", "174.00", p1.total().toString());
        Booking p2 = create(app, builder(app, 201, "11-05", 2, Membership.SILVER).extraBed(true));
        check("P2", "231.42", p2.total().toString());
        Booking p3 = p3(app); check("P3", "1702.56", p3.total().toString());
        app.bookings().usePricing(app.policies().get("Ramadan Offer"));
        Booking p4 = create(app, builder(app, 202, "02-15", 3, Membership.REGULAR));
        check("P4", "266.22", p4.total().toString());
        check("P5", "231.42", p2.total().toString());
        app.payments().select("PayFast"); app.bookings().pay(p1.id());
        check("Y1", BookingStatus.CONFIRMED, p1.status());
        app.bookings().usePricing(app.policies().get("Standard"));
        Booking y2 = create(app, builder(app, 301, "11-01", 20, Membership.REGULAR));
        app.payments().select("GlobalPay");
        String declined = rejected(() -> app.bookings().pay(y2.id()), PaymentException.class);
        check("Y2", "3784.50 | Rejected | PENDING", y2.total() + " | " + declined + " | " + y2.status());
        app.payments().select("PayFast"); app.bookings().pay(y2.id());
        check("Y3", BookingStatus.CONFIRMED, y2.status());
    }
    private void refunds() {
        String[] days = {"03-01", "03-06", "03-09"};
        String[] amounts = {"174.00", "87.00", "0.00"};
        for (int i = 0; i < days.length; i++) {
            HotelApplication app = hotel(days[i]); Booking b = p1(app);
            app.bookings().pay(b.id()); app.history().execute(new CancelBookingCommand(app.bookings(), b.id()));
            check("R" + (i + 1), amounts[i] + " | CANCELLED", b.refunded() + " | " + b.status());
        }
        HotelApplication gold = hotel("06-30"); Booking b = p3(gold);
        gold.bookings().pay(b.id()); gold.history().execute(new CancelBookingCommand(gold.bookings(), b.id()));
        check("R4", "1702.56 | CANCELLED", b.refunded() + " | " + b.status());
        HotelApplication unpaid = hotel("03-01"); Booking pending = p1(unpaid);
        unpaid.history().execute(new CancelBookingCommand(unpaid.bookings(), pending.id()));
        check("R5", "CANCELLED | 0.00 | unpaid", pending.status() + " | " + pending.refunded()
                + " | " + (pending.payment() == null ? "unpaid" : "paid"));
    }
    private void lifecycleAndUndo() {
        HotelApplication app = hotel("03-10");
        create(app, builder(app, 201, "03-10", 3, Membership.REGULAR));
        check("L1", "Rejected", rejected(() -> create(app, builder(app, 201, "03-12", 2, Membership.REGULAR)), RoomNotAvailableException.class));
        Booking adjacent = create(app, builder(app, 201, "03-13", 2, Membership.REGULAR));
        check("L2", BookingStatus.PENDING, adjacent.status());
        check("L3", "Rejected", rejected(() -> create(app, builder(app, 302, "03-10", 1, Membership.REGULAR)), RoomNotAvailableException.class));
        Booking pending = p1(app);
        check("L4", "Rejected", rejected(() -> app.history().execute(new CheckInCommand(app.bookings(), pending.id())), InvalidStateTransitionException.class));
        app.bookings().pay(pending.id());
        app.history().execute(new CheckInCommand(app.bookings(), pending.id()));
        app.history().execute(new CheckOutCommand(app.bookings(), pending.id()));
        long emailCount = app.email().sent().stream().filter(s -> s.contains("Booking #" + pending.id() + " |")).count();
        long auditCount = app.audit().entries().stream().filter(s -> s.contains("Booking #" + pending.id() + " ")).count();
        check("L5", "CHECKED_OUT | DIRTY | task true | email 4 | audited true",
                pending.status() + " | " + pending.room().status() + " | task " + app.housekeeping().hasOpenTask(pending.id())
                + " | email " + emailCount + " | audited " + (auditCount >= 4));
        // U1 and U2 must happen before L6, while the check-out can still be undone.
        app.history().undo();
        check("U1", "CHECKED_IN | OCCUPIED | tasks 0", pending.status() + " | " + pending.room().status()
                + " | tasks " + app.housekeeping().tasks().size());
        app.history().redo();
        check("U2", "CHECKED_OUT | DIRTY | task true", pending.status() + " | " + pending.room().status()
                + " | task " + app.housekeeping().hasOpenTask(pending.id()));
        app.housekeeping().clean(101);
        check("L6", "AVAILABLE | completed true", pending.room().status() + " | completed " + app.housekeeping().tasks().get(0).completed());
        HotelApplication noPhone = hotel("03-01");
        Booking noSms = create(noPhone, builder(noPhone, 101, "03-10", 3, Membership.REGULAR).guest(guest(Membership.REGULAR, "")));
        int before = noPhone.email().sent().size();
        noPhone.bookings().pay(noSms.id());
        check("L7", "email true | SMS 0", "email " + (noPhone.email().sent().size() == before + 1) + " | SMS " + noPhone.sms().sent().size());
        check("L8", "Rejected", rejected(() -> new Email("ahmad.mail.com"), ValidationException.class));
        HotelApplication refunded = hotel("03-01"); Booking paid = p1(refunded);
        refunded.bookings().pay(paid.id()); refunded.history().execute(new CancelBookingCommand(refunded.bookings(), paid.id()));
        String result = rejected(() -> refunded.history().undo(), UndoNotAllowedException.class);
        check("U3", "Rejected | CANCELLED | 174.00", result + " | " + paid.status() + " | " + paid.refunded());
    }
}
