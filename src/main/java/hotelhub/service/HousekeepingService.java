package hotelhub.service;

import java.util.*;
import hotelhub.model.*;
import hotelhub.notification.*;
import hotelhub.repository.RoomRepository;
import hotelhub.exception.ValidationException;

public final class HousekeepingService implements BookingObserver {
    private final RoomRepository rooms;
    private final AuditLog audit;
    private final Map<Long, HousekeepingTask> tasks = new LinkedHashMap<>();
    public HousekeepingService(RoomRepository rooms, AuditLog audit) { this.rooms = rooms; this.audit = audit; }
    @Override public void onEvent(BookingEvent event) {
        Map<String, Runnable> handlers = Map.of(
                "CHECK_OUT", () -> tasks.put(event.booking().id(),
                        new HousekeepingTask(event.booking().id(), event.booking().room().number())),
                "UNDO_CHECK_OUT", () -> tasks.remove(event.booking().id()));
        handlers.getOrDefault(event.action(), () -> { }).run();
    }
    public List<HousekeepingTask> tasks() { return List.copyOf(tasks.values()); }
    public boolean hasOpenTask(long bookingId) {
        HousekeepingTask task = tasks.get(bookingId);
        return task != null && !task.completed();
    }
    public void clean(int roomNumber) {
        Room room = rooms.find(roomNumber);
        if (room.status() != RoomStatus.DIRTY) throw new ValidationException("Only DIRTY rooms can be marked cleaned.");
        room.changeStatus(RoomStatus.AVAILABLE);
        for (HousekeepingTask task : tasks.values()) {
            if (task.roomNumber() == roomNumber && !task.completed()) task.complete();
        }
        audit.record("Housekeeping cleaned room " + roomNumber);
    }
}
