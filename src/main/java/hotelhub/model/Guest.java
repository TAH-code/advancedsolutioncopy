package hotelhub.model;

import hotelhub.exception.ValidationException;

public record Guest(String name, Email email, String phone, Membership membership) {
    public Guest {
        if (name == null || name.isBlank() || email == null || membership == null) {
            throw new ValidationException("Guest name, email and membership are required.");
        }
        name = name.trim();
        phone = phone == null ? "" : phone.trim();
    }
    public boolean hasPhone() { return !phone.isBlank(); }
}
