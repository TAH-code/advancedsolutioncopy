package hotelhub.model;

public enum RoomStatus {
    AVAILABLE(true, true), OCCUPIED(true, false), DIRTY(true, false), MAINTENANCE(false, false);
    private final boolean bookable;
    private final boolean readyForCheckIn;
    RoomStatus(boolean bookable, boolean readyForCheckIn) {
        this.bookable = bookable;
        this.readyForCheckIn = readyForCheckIn;
    }
    public boolean isBookable() { return bookable; }
    public boolean isReadyForCheckIn() { return readyForCheckIn; }
}
