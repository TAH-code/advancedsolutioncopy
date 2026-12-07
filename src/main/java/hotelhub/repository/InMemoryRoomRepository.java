package hotelhub.repository;

import java.util.*;
import hotelhub.model.Room;
import hotelhub.exception.ValidationException;

public final class InMemoryRoomRepository implements RoomRepository {
    private final Map<Integer, Room> rooms = new LinkedHashMap<>();
    @Override public void add(Room room) {
        if (rooms.putIfAbsent(room.number(), room) != null) throw new ValidationException("Duplicate room: " + room.number());
    }
    @Override public Room find(int number) {
        Room room = rooms.get(number);
        if (room == null) throw new ValidationException("Room not found: " + number);
        return room;
    }
    @Override public List<Room> all() { return List.copyOf(rooms.values()); }
}
