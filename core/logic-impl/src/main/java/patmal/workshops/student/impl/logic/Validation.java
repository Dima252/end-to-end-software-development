package patmal.workshops.student.impl.logic;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import org.apache.commons.validator.routines.EmailValidator;

/** Input checks shared by the managers. Every failed check is an {@link IllegalArgumentException}. */
final class Validation {

    private static final Pattern PERSON_ID = Pattern.compile("[A-Za-z0-9_-]{1,50}");
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 254;

    private Validation() {
    }

    static void requireNonNull(Object value, String what) {
        if (value == null) {
            throw new IllegalArgumentException(what + " must not be null");
        }
    }

    /**
     * The limits of the REST contract for an instructor or a student. They are checked here and not
     * only on the HTTP requests, because the lines of a CSV import never pass through a request object.
     */
    static void requireValidPerson(String id, String name, String email, String what) {
        requireNonNull(id, what + " id");
        if (!PERSON_ID.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    what + " id '" + id + "' must be 1 to 50 letters, digits, '-' or '_'");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(what + " name must not be blank");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    what + " name must have at most " + MAX_NAME_LENGTH + " characters, has " + name.length());
        }
        requireValidEmail(email, what + " e-mail");
        if (email.length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException(
                    what + " e-mail must have at most " + MAX_EMAIL_LENGTH + " characters, has " + email.length());
        }
    }

    /** The list and its elements must not be null, and no element may appear twice. */
    static void requireDistinct(Collection<?> values, String what) {
        requireNonNull(values, what);
        Set<Object> seen = new HashSet<>();
        for (Object value : values) {
            if (value == null) {
                throw new IllegalArgumentException(what + " must not contain null");
            }
            if (!seen.add(value)) {
                throw new IllegalArgumentException(what + ": '" + value + "' is listed more than once");
            }
        }
    }

    /** Accepts only a non-null address that commons-validator considers valid. */
    static void requireValidEmail(String email, String what) {
        if (!EmailValidator.getInstance().isValid(email)) {
            throw new IllegalArgumentException(what + " '" + email + "' is not valid");
        }
    }
}
