package hotelhub.factory;

import hotelhub.model.*;

public final class DoubleRoomFactory extends RoomFactory {
    @Override protected Room createRoom(int number, RoomStatus status) { return new DoubleRoom(number, status); }
}
