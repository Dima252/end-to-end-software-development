package patmal.workshops.student.impl.exception;

/**
 * The request conflicts with data that exists: an id that is taken, a workshop that already has an
 * instructor, or a student that is already in a team.
 *
 * <p>A subclass of {@link IllegalArgumentException}, because the API says that invalid operations
 * throw it.
 */
public class ConflictException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }

    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
