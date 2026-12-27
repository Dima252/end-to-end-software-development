package patmal.workshops.student.impl.exception;

/**
 * The request is well formed, but a rule of the system forbids it: the team size, the number of
 * students of an instructor, or a team for a workshop that has no instructor.
 *
 * <p>A subclass of {@link IllegalArgumentException}, because the API says that invalid operations
 * throw it.
 */
public class RuleViolationException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public RuleViolationException(String message) {
        super(message);
    }

    public RuleViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
