package hotelhub.notification;

import java.util.List;

public final class EventPublisher {
    private final List<BookingObserver> observers;
    public EventPublisher(List<BookingObserver> observers) { this.observers = List.copyOf(observers); }
    public void publish(BookingEvent event) { for (BookingObserver observer : observers) observer.onEvent(event); }
}
