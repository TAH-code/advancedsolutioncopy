package hotelhub.notification;

import java.io.PrintStream;
import java.util.*;

/** Console stand-in for email delivery; no real messages leave this application. */
public final class EmailNotifier implements BookingObserver {
    private final PrintStream out;
    private final List<String> sent = new ArrayList<>();
    public EmailNotifier(PrintStream out) { this.out = out; }
    @Override public void onEvent(BookingEvent event) {
        String message = "[EMAIL] " + event.booking().guest().email() + " | Booking #" + event.booking().id()
                + " | " + event.action() + " | " + event.after();
        sent.add(message); out.println(message);
    }
    public List<String> sent() { return List.copyOf(sent); }
}
