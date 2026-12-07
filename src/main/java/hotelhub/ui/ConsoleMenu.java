package hotelhub.ui;

import java.io.PrintStream;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import hotelhub.HotelApplication;
import hotelhub.model.*;
import hotelhub.command.*;
import hotelhub.exception.ValidationException;

public final class ConsoleMenu {
    private final HotelApplication app;
    private final AcceptanceScenarios scenarios;
    private final Scanner input;
    private final PrintStream out;
    public ConsoleMenu(HotelApplication app, AcceptanceScenarios scenarios, Scanner input, PrintStream out) {
        this.app = app; this.scenarios = scenarios; this.input = input; this.out = out;
    }
    public void run() {
        out.println("HotelHub - hotel booking console");
        out.println("Today: " + app.bookings().today() + " | Data is kept in memory only.");
        boolean running = true;
        while (running) {
            out.println("\n1 Receptionist | 2 Housekeeping | 3 Manager | 4 Run acceptance scenarios | 0 Exit");
            try {
                switch (read("Role")) {
                    case "1" -> receptionist();
                    case "2" -> housekeeping();
                    case "3" -> manager();
                    case "4" -> scenarios.run();
                    case "0" -> running = false;
                    default -> out.println("Choose an option shown above.");
                }
            } catch (RuntimeException e) { out.println("Error: " + e.getMessage()); }
        }
        out.println("Goodbye.");
    }
    private void receptionist() {
        boolean back = false;
        while (!back) {
            out.println("\nReceptionist: 1 Rooms | 2 Bookings | 3 Create | 4 Pay | 5 Check in | 6 Check out"
                    + " | 7 Cancel | 8 No-show | 9 Undo | 10 Redo | 11 Booking details | 0 Back");
            try {
                switch (read("Action")) {
                    case "1" -> app.bookings().rooms().forEach(out::println);
                    case "2" -> app.bookings().all().forEach(out::println);
                    case "3" -> createBooking();
                    case "4" -> app.bookings().pay(id());
                    case "5" -> app.history().execute(new CheckInCommand(app.bookings(), id()));
                    case "6" -> app.history().execute(new CheckOutCommand(app.bookings(), id()));
                    case "7" -> {
                        long id = id();
                        app.history().execute(new CancelBookingCommand(app.bookings(), id));
                        out.println("Refund: " + app.bookings().find(id).refunded() + " USD");
                    }
                    case "8" -> app.bookings().noShow(id());
                    case "9" -> app.history().undo();
                    case "10" -> app.history().redo();
                    case "11" -> details(app.bookings().find(id()));
                    case "0" -> back = true;
                    default -> out.println("Choose an option shown above.");
                }
            } catch (RuntimeException e) { out.println("Error: " + e.getMessage()); }
        }
    }
    private void createBooking() {
        Guest guest = new Guest(read("Guest name"), new Email(read("Email")), read("Phone (blank for none)"),
                Membership.valueOf(read("Membership REGULAR / SILVER / GOLD").toUpperCase(Locale.ROOT)));
        Room room = app.bookings().room(Integer.parseInt(read("Room number")));
        LocalDate in = LocalDate.parse(read("Check-in YYYY-MM-DD"));
        LocalDate end = LocalDate.parse(read("Check-out YYYY-MM-DD"));
        BookingBuilder builder = new BookingBuilder().guest(guest).room(room).dates(in, end)
                .extraBed(yes("Extra bed? y/n")).airportPickup(yes("Airport pickup? y/n"))
                .lateCheckout(yes("Late checkout? y/n")).specialRequests(read("Special requests (optional)"));
        CreateBookingCommand command = new CreateBookingCommand(app.bookings(), builder);
        app.history().execute(command);
        details(command.booking());
    }
    private void details(Booking booking) {
        out.println(booking);
        out.println("Email: " + booking.guest().email() + " | Membership: " + booking.guest().membership());
        out.println("Nights: " + booking.dates().nights() + " | Extras: " + booking.extras());
        out.println("Special requests: " + booking.specialRequests() + " | Pricing: " + booking.pricingPolicy());
        out.println("Paid through: " + (booking.payment() == null ? "Unpaid" : booking.payment().gateway().name())
                + " | Refunded: " + booking.refunded());
    }
    private void housekeeping() {
        boolean back = false;
        while (!back) {
            out.println("\nHousekeeping: 1 Tasks | 2 Mark room cleaned | 3 Rooms | 0 Back");
            try {
                switch (read("Action")) {
                    case "1" -> app.housekeeping().tasks().forEach(out::println);
                    case "2" -> app.housekeeping().clean(Integer.parseInt(read("Room number")));
                    case "3" -> app.bookings().rooms().forEach(out::println);
                    case "0" -> back = true;
                    default -> out.println("Choose an option shown above.");
                }
            } catch (RuntimeException e) { out.println("Error: " + e.getMessage()); }
        }
    }
    private void manager() {
        boolean back = false;
        while (!back) {
            out.println("\nManager: 1 Change pricing | 2 Change payment provider | 3 Monthly report | 4 Audit log | 5 Settings | 0 Back");
            try {
                switch (read("Action")) {
                    case "1" -> {
                        String name = read("Pricing: Standard / Ramadan Offer");
                        if (!app.policies().containsKey(name)) throw new ValidationException("Unknown pricing policy.");
                        app.bookings().usePricing(app.policies().get(name)); app.audit().record("Manager selected pricing " + name);
                    }
                    case "2" -> {
                        String provider = read("Provider: PayFast / GlobalPay");
                        app.payments().select(provider); app.audit().record("Manager selected payment provider " + provider);
                    }
                    case "3" -> {
                        YearMonth month = YearMonth.parse(read("Month YYYY-MM"));
                        app.reports().printAndExport(month, Path.of("reports", "report-" + month + ".txt"));
                    }
                    case "4" -> app.audit().entries().forEach(out::println);
                    case "5" -> out.println("Today: " + app.bookings().today() + " | Pricing: " + app.bookings().pricingName()
                            + " | Provider: " + app.payments().activeName());
                    case "0" -> back = true;
                    default -> out.println("Choose an option shown above.");
                }
            } catch (RuntimeException e) { out.println("Error: " + e.getMessage()); }
        }
    }
    private String read(String prompt) {
        out.print(prompt + ": ");
        if (!input.hasNextLine()) return "0";
        return input.nextLine().trim();
    }
    private long id() { return Long.parseLong(read("Booking ID")); }
    private boolean yes(String prompt) {
        String answer = read(prompt);
        if (answer.equalsIgnoreCase("y")) return true;
        if (answer.equalsIgnoreCase("n")) return false;
        throw new ValidationException("Enter y or n.");
    }
}
