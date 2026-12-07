package hotelhub.service;

import java.nio.file.*;
import java.io.IOException;
import java.util.*;
import hotelhub.factory.RoomFactory;
import hotelhub.model.*;
import hotelhub.repository.RoomRepository;
import hotelhub.exception.ValidationException;

public final class RoomLoader {
    private final Map<String, RoomFactory> factories;
    private final RoomRepository rooms;
    public RoomLoader(Map<String, RoomFactory> factories, RoomRepository rooms) {
        this.factories = Map.copyOf(factories); this.rooms = rooms;
    }
    public void load(Path path) {
        try {
            List<Room> loaded = new ArrayList<>();
            Set<Integer> numbers = new HashSet<>();
            for (Room room : rooms.all()) numbers.add(room.number());
            int lineNumber = 0;
            for (String raw : Files.readAllLines(path)) {
                lineNumber++;
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] fields = line.split(";", -1);
                try {
                    if (fields.length < 2 || fields.length > 3) throw new IllegalArgumentException("Expected TYPE;NUMBER[;STATUS]");
                    RoomFactory factory = factories.get(fields[0].trim());
                    if (factory == null) throw new IllegalArgumentException("Unknown room type: " + fields[0]);
                    int number = Integer.parseInt(fields[1].trim());
                    if (!numbers.add(number)) throw new IllegalArgumentException("Duplicate room: " + number);
                    RoomStatus status = fields.length == 3 ? RoomStatus.valueOf(fields[2].trim()) : RoomStatus.AVAILABLE;
                    loaded.add(factory.create(number, status));
                } catch (IllegalArgumentException e) {
                    throw new ValidationException("rooms.txt line " + lineNumber + ": " + e.getMessage());
                }
            }
            if (loaded.isEmpty()) throw new ValidationException("Room file contains no rooms.");
            for (Room room : loaded) rooms.add(room);
        } catch (IOException e) { throw new ValidationException("Cannot read rooms file: " + path); }
    }
}
