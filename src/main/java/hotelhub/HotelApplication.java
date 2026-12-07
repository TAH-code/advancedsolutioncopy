package hotelhub;

import java.util.Map;
import hotelhub.service.*;
import hotelhub.command.CommandHistory;
import hotelhub.notification.*;
import hotelhub.pricing.PricingPolicy;
import hotelhub.report.ReportService;

public record HotelApplication(BookingService bookings, PaymentService payments,
        HousekeepingService housekeeping, CommandHistory history, ReportService reports,
        AuditLog audit, EmailNotifier email, SmsNotifier sms, Map<String, PricingPolicy> policies) {
    public HotelApplication { policies = Map.copyOf(policies); }
}
