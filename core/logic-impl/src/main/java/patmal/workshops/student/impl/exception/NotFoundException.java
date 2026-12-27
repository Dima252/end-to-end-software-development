package patmal.workshops.student.impl.exception;

/**
 * An id (or an object) names something that does not exist in this system.
 *
 * <p>A subclass of {@link IllegalArgumentException}, because the API says that invalid operations
 * throw it.
 */
public class NotFoundException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
