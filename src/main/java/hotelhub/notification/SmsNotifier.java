package hotelhub.notification;

import java.io.PrintStream;
import java.util.*;

public final class SmsNotifier implements BookingObserver {
    private final PrintStream out;
    private final List<String> sent = new ArrayList<>();
    public SmsNotifier(PrintStream out) { this.out = out; }
    @Override public void onEvent(BookingEvent event) {
        if (!event.booking().guest().hasPhone()) return;
        String message = "[SMS] " + event.booking().guest().phone() + " | Booking #" + event.booking().id()
                + " | " + event.action() + " | " + event.after();
        sent.add(message); out.println(message);
    }
    public List<String> sent() { return List.copyOf(sent); }
}
