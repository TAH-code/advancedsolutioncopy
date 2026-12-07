package hotelhub;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import hotelhub.command.*;
import hotelhub.exception.*;
import hotelhub.factory.RoomFactory;
import hotelhub.model.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.repository.*;
import hotelhub.service.RoomLoader;
import com.thirdparty.*;

/** A small dependency-free regression suite. Run ./test.sh; a failure exits nonzero. */
public final class BusinessRulesTest {
    private static int passed;
    private static HotelApplication hotel(String date) {
        return Main.createApplication(Clock.fixed(LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC),
                Path.of("rooms.txt"), new Properties(), new PrintStream(OutputStream.nullOutputStream()));
    }
    private static BookingBuilder builder(HotelApplication app, int number, String in, String end, Membership membership) {
        return new BookingBuilder().guest(new Guest("Lina", new Email("lina@mail.com"), "", membership))
                .room(app.bookings().room(number)).dates(LocalDate.parse(in), LocalDate.parse(end));
    }
    private static Booking create(HotelApplication app, int number, String in, String end) {
        CreateBookingCommand command = new CreateBookingCommand(app.bookings(), builder(app, number, in, end, Membership.REGULAR));
        app.history().execute(command); return command.booking();
    }
    private static void check(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
        passed++; System.out.println("PASS " + name);
    }
    private static void rejects(String name, Class<? extends Throwable> type, Runnable action) {
        try { action.run(); }
        catch (Throwable error) { check(name, type.isAssignableFrom(error.getClass())); return; }
        throw new AssertionError(name + " did not reject");
    }
    public static void main(String[] args) throws Exception {
        valuesAndPricing(); transitions(); undoAndRedo(); reportsAndRepositories(); adaptersAndLoader();
        System.out.println("Regression result: " + passed + " passed, 0 failed.");
    }
    private static void valuesAndPricing() {
        rejects("invalid email", ValidationException.class, () -> new Email("x@invalid"));
        rejects("blank guest name", ValidationException.class, () -> new Guest(" ", new Email("x@y.com"), "", Membership.REGULAR));
        rejects("same-day dates", ValidationException.class, () -> new DateRange(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 1)));
        rejects("reversed dates", ValidationException.class, () -> new DateRange(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 1)));
        HotelApplication app = hotel("2026-03-01");
        rejects("builder required fields", ValidationException.class, () -> app.bookings().create(new BookingBuilder()));
        rejects("builder missing dates", ValidationException.class, () -> app.bookings().create(new BookingBuilder()
                .guest(new Guest("Lina", new Email("lina@mail.com"), "", Membership.REGULAR)).room(app.bookings().room(101))));
        Booking gold = app.bookings().create(builder(app,301,"2026-07-01","2026-07-09",Membership.GOLD).airportPickup(true).lateCheckout(true));
        check("no intermediate rounding", gold.total().equals(Money.of("1702.56")));
        DateRange dates = gold.dates();
        PriceCalculator a = new ExtraBed(new AirportPickup(new LateCheckout(new BasePriceCalculator())));
        PriceCalculator b = new LateCheckout(new ExtraBed(new AirportPickup(new BasePriceCalculator())));
        check("decorators combine in either order", a.calculate(gold.room(), dates).equals(b.calculate(gold.room(), dates)));
        app.bookings().usePricing(app.policies().get("Ramadan Offer"));
        Booking offer = app.bookings().create(builder(app,301,"2026-08-01","2026-08-09",Membership.GOLD).airportPickup(true).lateCheckout(true));
        check("Ramadan replaces all standard discounts", offer.total().equals(Money.of("1488.86")));
        check("existing price is immutable after policy switch", gold.total().equals(Money.of("1702.56")));
        check("HALF_UP money rounding", Money.of("1.005").toString().equals("1.01"));
        rejects("extras collection is unmodifiable", UnsupportedOperationException.class, () -> gold.extras().add("free"));
    }
    private static void transitions() {
        HotelApplication before = hotel("2026-03-09");
        Booking b = create(before,101,"2026-03-10","2026-03-13");
        rejects("pending cannot check in", InvalidStateTransitionException.class, () -> before.bookings().checkIn(b.id()));
        rejects("pending cannot check out", InvalidStateTransitionException.class, () -> before.bookings().checkOut(b.id()));
        rejects("pending cannot be no-show", InvalidStateTransitionException.class, () -> before.bookings().noShow(b.id()));
        before.bookings().pay(b.id());
        rejects("cannot pay twice", InvalidStateTransitionException.class, () -> before.bookings().pay(b.id()));
        rejects("cannot check in early", ValidationException.class, () -> before.bookings().checkIn(b.id()));
        rejects("cannot mark no-show early", ValidationException.class, () -> before.bookings().noShow(b.id()));
        HotelApplication app = hotel("2026-03-10");
        Booking late = create(app,102,"2026-03-09","2026-03-11"); app.bookings().pay(late.id());
        rejects("cannot check in late", ValidationException.class, () -> app.bookings().checkIn(late.id()));
        app.bookings().noShow(late.id());
        check("no-show keeps payment and gives no refund", late.status() == BookingStatus.NO_SHOW && !late.refunded().isPositive() && late.payment() != null);
        create(app,102,"2026-03-09","2026-03-11");
        check("no-show releases reservation dates", app.bookings().all().size() == 2);
        Booking first = create(app,101,"2026-03-10","2026-03-13"); app.bookings().pay(first.id()); app.bookings().checkIn(first.id());
        rejects("checked-in cancellation is invalid", InvalidStateTransitionException.class, () -> app.bookings().cancel(first.id()));
        app.bookings().checkOut(first.id());
        rejects("cannot check out twice", InvalidStateTransitionException.class, () -> app.bookings().checkOut(first.id()));
        Booking second = create(app,101,"2026-03-13","2026-03-15");
        check("adjacent reservation is allowed on dirty room", second.status() == BookingStatus.PENDING);
        HotelApplication dirty = hotel("2026-03-10");
        Booking d = create(dirty,101,"2026-03-10","2026-03-13"); dirty.bookings().pay(d.id()); d.room().changeStatus(RoomStatus.DIRTY);
        rejects("dirty room prevents check-in", RoomNotAvailableException.class, () -> dirty.bookings().checkIn(d.id()));
        dirty.housekeeping().clean(101); dirty.bookings().checkIn(d.id());
        check("cleaned room permits check-in", d.status() == BookingStatus.CHECKED_IN);
        rejects("cannot clean occupied room", ValidationException.class, () -> dirty.housekeeping().clean(101));
        HotelApplication cancel = hotel("2026-03-08");
        Booking c = create(cancel,101,"2026-03-10","2026-03-13"); cancel.bookings().pay(c.id()); cancel.bookings().cancel(c.id());
        check("exactly two days gives 50 percent", c.refunded().equals(Money.of("87.00")));
        rejects("cannot cancel twice", InvalidStateTransitionException.class, () -> cancel.bookings().cancel(c.id()));
        rejects("cancelled booking cannot be paid", InvalidStateTransitionException.class, () -> cancel.bookings().pay(c.id()));
        HotelApplication seven = hotel("2026-03-03");
        Booking s = create(seven,101,"2026-03-10","2026-03-13"); seven.bookings().pay(s.id()); seven.bookings().cancel(s.id());
        check("exactly seven days gives full refund", s.refunded().equals(Money.of("174.00")));
    }
    private static void undoAndRedo() {
        HotelApplication app = hotel("2026-03-10");
        Booking b = create(app,101,"2026-03-10","2026-03-13"); app.bookings().pay(b.id());
        app.history().execute(new CheckInCommand(app.bookings(), b.id()));
        app.history().execute(new CheckOutCommand(app.bookings(), b.id()));
        app.history().undo(); app.history().undo();
        check("multi-level undo restores CONFIRMED and AVAILABLE", b.status() == BookingStatus.CONFIRMED && b.room().status() == RoomStatus.AVAILABLE);
        check("multi-level undo removes housekeeping task", app.housekeeping().tasks().isEmpty());
        app.history().redo(); app.history().redo();
        check("multi-level redo restores check-out and task", b.status() == BookingStatus.CHECKED_OUT && app.housekeeping().hasOpenTask(b.id()));
        app.housekeeping().clean(101);
        rejects("undo after cleaning is refused", UndoNotAllowedException.class, () -> app.history().undo());
        check("refused undo preserves stacks", app.history().undoCount() == 3 && app.history().redoCount() == 0);
        HotelApplication pending = hotel("2026-03-01");
        Booking one = create(pending,101,"2026-03-10","2026-03-13");
        Booking two = create(pending,102,"2026-03-10","2026-03-13");
        pending.history().undo(); pending.history().undo();
        check("multi-level create undo removes reservations", pending.bookings().all().isEmpty());
        pending.bookings().usePricing(pending.policies().get("Ramadan Offer"));
        pending.history().redo(); pending.history().redo();
        check("redo keeps original IDs and frozen prices", pending.bookings().find(one.id()) == one && pending.bookings().find(two.id()) == two && one.total().equals(Money.of("174.00")));
        pending.history().execute(new CancelBookingCommand(pending.bookings(), two.id()));
        pending.history().undo(); pending.history().undo();
        check("undo cancel followed by undo create works", pending.bookings().all().size() == 1);
        pending.history().redo();
        create(pending,103,"2026-03-10","2026-03-13");
        rejects("new command clears redo", UndoNotAllowedException.class, () -> pending.history().redo());
        HotelApplication paid = hotel("2026-03-10");
        Booking zero = create(paid,101,"2026-03-10","2026-03-13"); paid.bookings().pay(zero.id());
        paid.history().execute(new CancelBookingCommand(paid.bookings(),zero.id())); paid.history().undo();
        check("zero-refund cancellation can be undone", zero.status() == BookingStatus.CONFIRMED);
        rejects("cannot undo paid creation", UndoNotAllowedException.class, () -> paid.history().undo());
        HotelApplication conflict = hotel("2026-03-01");
        Booking old = create(conflict,101,"2026-03-10","2026-03-13");
        CancelBookingCommand command = new CancelBookingCommand(conflict.bookings(),old.id()); command.execute();
        create(conflict,101,"2026-03-10","2026-03-13");
        rejects("undo cancel cannot cause a date overlap", RoomNotAvailableException.class, command::undo);
        check("audit includes undo redo and refusals", app.audit().entries().stream().anyMatch(e -> e.contains("UNDO REFUSED"))
                && app.audit().entries().stream().anyMatch(e -> e.contains("REDO ")));
    }
    private static void reportsAndRepositories() throws Exception {
        HotelApplication app = hotel("2026-01-01");
        Booking b = create(app,101,"2026-01-30","2026-02-03"); app.bookings().pay(b.id());
        check("occupancy clips nights at month boundaries", app.reports().generate(YearMonth.of(2026,1)).bookedNights() == 2
                && app.reports().generate(YearMonth.of(2026,2)).bookedNights() == 2);
        check("denominator includes all eight rooms", app.reports().generate(YearMonth.of(2026,2)).possibleNights() == 224);
        check("revenue belongs to check-in month", app.reports().generate(YearMonth.of(2026,1)).netRevenue().equals(Money.of("232.00"))
                && app.reports().generate(YearMonth.of(2026,2)).netRevenue().equals(Money.of("0.00")));
        create(app,102,"2026-01-30","2026-02-03");
        check("pending excluded from report", app.reports().generate(YearMonth.of(2026,1)).bookedNights() == 2);
        app.bookings().cancel(b.id());
        check("literal specified revenue formula subtracts refunds", app.reports().generate(YearMonth.of(2026,1)).netRevenue().equals(Money.of("-232.00")));
        Path output=Path.of("build/test-report.txt"); app.reports().printAndExport(YearMonth.of(2026,1),output);
        check("text report is exported", Files.readString(output).contains("Revenue: -232.00 USD"));
        rejects("booking collection is unmodifiable", UnsupportedOperationException.class, () -> app.bookings().all().clear());
        rejects("room collection is unmodifiable", UnsupportedOperationException.class, () -> app.bookings().rooms().clear());
        rejects("missing booking has meaningful error", ValidationException.class, () -> app.bookings().find(999));
        rejects("unknown provider rejected", ValidationException.class, () -> app.payments().select("Unknown"));
        HotelApplication original = hotel("2026-03-01");
        original.payments().select("GlobalPay");
        Booking c = create(original,101,"2026-03-10","2026-03-13"); original.bookings().pay(c.id());
        original.payments().select("PayFast"); original.bookings().cancel(c.id());
        check("refund uses original provider after switch", c.payment().gateway().name().equals("GlobalPay") && c.refunded().equals(c.total()));
    }
    private static void adaptersAndLoader() throws Exception {
        PayFastAdapter pf = new PayFastAdapter(new PayFastClient(),"demo");
        GlobalPayAdapter gp = new GlobalPayAdapter(new GlobalPayGateway(),"demo");
        check("PayFast accepts exact limit", pf.charge(Money.of("5000.00"),"limit").startsWith("PF-"));
        rejects("PayFast rejects one cent over", PaymentException.class, () -> pf.charge(Money.of("5000.01"),"limit"));
        check("GlobalPay accepts exact limit", gp.charge(Money.of("3000.00"),"limit").startsWith("GP-"));
        rejects("GlobalPay rejects one cent over", PaymentException.class, () -> gp.charge(Money.of("3000.01"),"limit"));
        rejects("SDK exception is translated", PaymentException.class, () -> gp.refund("x",Money.of("0.00")));
        RoomRepository rooms = new InMemoryRoomRepository();
        RoomFactory factory = new RoomFactory() {
            @Override protected Room createRoom(int number, RoomStatus status) { return new SingleRoom(number,status); }
        };
        Path file=Path.of("build/test-rooms.txt"); Files.writeString(file,"# registered new type\nNEW_TYPE;999\n");
        new RoomLoader(Map.of("NEW_TYPE",factory),rooms).load(file);
        check("new room type needs no loader change", rooms.find(999).status() == RoomStatus.AVAILABLE);
        Files.writeString(file,"NEW_TYPE;998\nNEW_TYPE;999\n");
        rejects("loader rejects duplicate room number", ValidationException.class, () -> new RoomLoader(Map.of("NEW_TYPE",factory),rooms).load(file));
        check("invalid room file does not partially load", rooms.all().size() == 1);
        Files.writeString(file,"UNKNOWN;1\n");
        rejects("unknown room type has clear error", ValidationException.class, () -> new RoomLoader(Map.of(),rooms).load(file));
    }
}
