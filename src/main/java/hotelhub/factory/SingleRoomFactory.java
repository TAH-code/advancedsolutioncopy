package hotelhub.factory;

import hotelhub.model.*;

public final class SingleRoomFactory extends RoomFactory {
    @Override protected Room createRoom(int number, RoomStatus status) { return new SingleRoom(number, status); }
}
