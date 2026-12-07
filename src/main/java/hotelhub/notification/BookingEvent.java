package hotelhub.notification;

import hotelhub.model.*;

public record BookingEvent(Booking booking, BookingStatus before, BookingStatus after, String action) { }
