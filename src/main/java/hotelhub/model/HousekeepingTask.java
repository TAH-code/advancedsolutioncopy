package hotelhub.model;

public final class HousekeepingTask {
    private final long bookingId;
    private final int roomNumber;
    private boolean completed;
    public HousekeepingTask(long bookingId, int roomNumber) { this.bookingId = bookingId; this.roomNumber = roomNumber; }
    public long bookingId() { return bookingId; }
    public int roomNumber() { return roomNumber; }
    public boolean completed() { return completed; }
    public void complete() { completed = true; }
    @Override public String toString() { return "Booking #" + bookingId + " | room " + roomNumber + " | " + (completed ? "DONE" : "TO DO"); }
}
