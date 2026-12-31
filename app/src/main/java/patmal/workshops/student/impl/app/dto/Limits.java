package patmal.workshops.student.impl.app.dto;

/** The limits that the REST contract sets for the fields of the requests. */
final class Limits {

    static final String PERSON_ID = "[A-Za-z0-9_-]{1,50}";
    static final String PERSON_ID_MESSAGE = "must be 1 to 50 letters, digits, '-' or '_'";
    static final int NAME = 100;
    static final int EMAIL = 254;
    static final int DESCRIPTION = 500;

    private Limits() {
    }
}
