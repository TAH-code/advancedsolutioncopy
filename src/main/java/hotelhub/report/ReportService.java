package hotelhub.report;

import java.math.*;
import java.time.*;
import java.nio.file.*;
import java.io.*;
import hotelhub.model.*;
import hotelhub.repository.*;
import hotelhub.exception.ValidationException;

public final class ReportService {
    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final PrintStream out;
    public ReportService(BookingRepository bookings, RoomRepository rooms, PrintStream out) {
        this.bookings = bookings; this.rooms = rooms; this.out = out;
    }
    public MonthlyReport generate(YearMonth month) {
        LocalDate start = month.atDay(1), end = month.plusMonths(1).atDay(1);
        long bookedNights = 0;
        Money gross = Money.of("0.00"), refunds = Money.of("0.00");
        for (Booking booking : bookings.all()) {
            if (booking.state().countsForReport()) bookedNights += booking.dates().nightsIn(start, end);
            // Revenue and refunds belong to the booking's check-in month.
            if (YearMonth.from(booking.dates().checkIn()).equals(month)) {
                if (booking.state().countsForReport()) gross = gross.add(booking.total());
                refunds = refunds.add(booking.refunded());
            }
        }
        long possible = (long) rooms.all().size() * month.lengthOfMonth();
        BigDecimal occupancy = possible == 0 ? new BigDecimal("0.00")
                : BigDecimal.valueOf(bookedNights).multiply(new BigDecimal("100"))
                  .divide(BigDecimal.valueOf(possible), 2, RoundingMode.HALF_UP);
        return new MonthlyReport(month, bookedNights, possible, occupancy, gross, refunds, gross.subtract(refunds));
    }
    public void printAndExport(YearMonth month, Path path) {
        MonthlyReport report = generate(month);
        try {
            if (path.getParent() != null) Files.createDirectories(path.getParent());
            Files.writeString(path, report.text());
        } catch (IOException e) { throw new ValidationException("Cannot export report: " + e.getMessage()); }
        out.print(report.text()); out.println("Saved to " + path);
    }
}
