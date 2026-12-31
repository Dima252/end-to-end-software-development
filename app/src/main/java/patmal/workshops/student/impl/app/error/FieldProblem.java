package patmal.workshops.student.impl.app.error;

/** One entry of the {@code errors} array: a field of the request that is wrong, and why. */
record FieldProblem(String field, String message) {
}
