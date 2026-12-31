package patmal.workshops.student.impl.app.dto;

/** A workshop. {@code instructorId} is null while it has no instructor. */
public record WorkshopResponse(Integer id, String name, String description, String instructorId) {
}
