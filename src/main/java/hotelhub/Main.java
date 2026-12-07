package hotelhub;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import com.thirdparty.*;
import hotelhub.command.*;
import hotelhub.factory.*;
import hotelhub.model.*;
import hotelhub.notification.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.repository.*;
import hotelhub.report.*;
import hotelhub.service.*;
import hotelhub.state.*;
import hotelhub.ui.*;
import hotelhub.exception.ValidationException;

/** Composition root: all concrete infrastructure is constructed here. */
public final class Main {
    private Main() { }
    public static HotelApplication createApplication(Clock clock, Path roomFile, Properties config, PrintStream out) {
        RoomRepository rooms = new InMemoryRoomRepository();
        BookingRepository bookings = new InMemoryBookingRepository();
        Map<String, RoomFactory> factories = Map.of("SINGLE", new SingleRoomFactory(),
                "DOUBLE", new DoubleRoomFactory(), "SUITE", new SuiteRoomFactory());
        new RoomLoader(factories, rooms).load(roomFile);
        Map<BookingStatus, BookingState> states = Map.of(
                BookingStatus.PENDING, new PendingState(), BookingStatus.CONFIRMED, new ConfirmedState(),
                BookingStatus.CHECKED_IN, new CheckedInState(), BookingStatus.CHECKED_OUT, new CheckedOutState(),
                BookingStatus.CANCELLED, new CancelledState(), BookingStatus.NO_SHOW, new NoShowState());
        Map<String, PaymentGateway> gateways = Map.of(
                "PayFast", new PayFastAdapter(new PayFastClient(), config.getProperty("payment.payfast.key", "demo")),
                "GlobalPay", new GlobalPayAdapter(new GlobalPayGateway(), config.getProperty("payment.globalpay.token", "demo")));
        PaymentService payments = new PaymentService(gateways, config.getProperty("payment.provider", "PayFast"));
        Map<String, PricingPolicy> policies = Map.of("Standard", new StandardPricingPolicy(), "Ramadan Offer", new RamadanPricingPolicy());
        RefundPolicy standardRefund = new StandardRefundPolicy();
        Map<Membership, RefundPolicy> refunds = Map.of(Membership.REGULAR, standardRefund,
                Membership.SILVER, standardRefund, Membership.GOLD, new GoldRefundPolicy());
        AuditLog audit = new AuditLog(clock, out);
        EmailNotifier email = new EmailNotifier(out);
        SmsNotifier sms = new SmsNotifier(out);
        HousekeepingService housekeeping = new HousekeepingService(rooms, audit);
        EventPublisher events = new EventPublisher(List.of(email, sms, housekeeping, audit));
        BookingService service = new BookingService(bookings, rooms, payments, states, refunds,
                events, housekeeping, clock, policies.get("Standard"));
        return new HotelApplication(service, payments, housekeeping, new CommandHistory(audit),
                new ReportService(bookings, rooms, out), audit, email, sms, policies);
    }
    public static void main(String[] args) {
        try {
            List<String> arguments = List.of(args);
            Properties config = new Properties();
            Path configFile = Path.of("hotelhub.properties");
            if (Files.exists(configFile)) {
                try (Reader reader = Files.newBufferedReader(configFile)) { config.load(reader); }
            }
            Path roomFile = Path.of(config.getProperty("rooms.file", "rooms.txt"));
            Clock clock = Clock.systemDefaultZone();
            int dateOption = arguments.indexOf("--date");
            if (dateOption >= 0) {
                if (dateOption + 1 >= arguments.size()) throw new ValidationException("Use --date YYYY-MM-DD.");
                LocalDate date = LocalDate.parse(arguments.get(dateOption + 1));
                clock = Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
            }
            Function<LocalDate, HotelApplication> fixtures = date -> createApplication(
                    Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC), roomFile, config,
                    new PrintStream(OutputStream.nullOutputStream()));
            AcceptanceScenarios scenarios = new AcceptanceScenarios(fixtures, System.out);
            if (arguments.contains("--acceptance")) {
                if (!scenarios.run()) System.exit(1);
                return;
            }
            HotelApplication application = createApplication(clock, roomFile, config, System.out);
            new ConsoleMenu(application, scenarios, new Scanner(System.in), System.out).run();
        } catch (Exception e) {
            System.err.println("HotelHub: " + e.getMessage());
            System.exit(1);
        }
    }
}
