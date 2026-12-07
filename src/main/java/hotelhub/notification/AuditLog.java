package hotelhub.notification;

import java.io.PrintStream;
import java.time.Clock;
import java.util.*;

public final class AuditLog implements BookingObserver {
    private final Clock clock;
    private final PrintStream out;
    private final List<String> entries = new ArrayList<>();
    public AuditLog(Clock clock, PrintStream out) { this.clock = clock; this.out = out; }
    public void record(String message) {
        String entry = clock.instant() + " | " + message;
        entries.add(entry); out.println("[AUDIT] " + entry);
    }
    @Override public void onEvent(BookingEvent event) {
        record("Booking #" + event.booking().id() + " " + event.action() + " " + event.before() + " -> " + event.after());
    }
    public List<String> entries() { return List.copyOf(entries); }
}
