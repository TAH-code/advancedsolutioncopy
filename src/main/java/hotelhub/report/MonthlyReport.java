package hotelhub.report;

import java.math.BigDecimal;
import java.time.YearMonth;
import hotelhub.model.Money;

public record MonthlyReport(YearMonth month, long bookedNights, long possibleNights,
        BigDecimal occupancyPercent, Money grossRevenue, Money refunds, Money netRevenue) {
    public String text() {
        return "HOTELHUB MONTHLY REPORT - " + month + "\n"
            + "Booked room-nights: " + bookedNights + " / " + possibleNights + "\n"
            + "Occupancy rate: " + occupancyPercent.toPlainString() + "%\n"
            + "Eligible booking totals: " + grossRevenue + " USD\n"
            + "Refunds: " + refunds + " USD\n"
            + "Revenue: " + netRevenue + " USD\n";
    }
}
