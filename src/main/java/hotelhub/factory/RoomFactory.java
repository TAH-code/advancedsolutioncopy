package hotelhub.factory;

import hotelhub.model.*;

/** Creator: the factory method is implemented by a creator for each room type. */
public abstract class RoomFactory {
    public final Room create(int number, RoomStatus status) { return createRoom(number, status); }
    protected abstract Room createRoom(int number, RoomStatus status);
}
