package hotelhub.repository;

import java.util.List;
import hotelhub.model.Room;

public interface RoomRepository {
    void add(Room room);
    Room find(int number);
    List<Room> all();
}
