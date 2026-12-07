package hotelhub.model;

import hotelhub.exception.ValidationException;

public record Email(String value) {
    public Email {
        if (value == null || !value.trim().matches("^[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+$")) {
            throw new ValidationException("Invalid email: " + value);
        }
        value = value.trim();
    }
    @Override public String toString() { return value; }
}
