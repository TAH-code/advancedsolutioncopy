package hotelhub.factory;

import hotelhub.model.*;

public final class SuiteRoomFactory extends RoomFactory {
    @Override protected Room createRoom(int number, RoomStatus status) { return new SuiteRoom(number, status); }
}
