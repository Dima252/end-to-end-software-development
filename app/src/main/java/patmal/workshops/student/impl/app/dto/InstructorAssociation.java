package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** The body of {@code PUT /api/workshops/{id}/instructor}. */
public record InstructorAssociation(
        @NotNull @Pattern(regexp = Limits.PERSON_ID, message = Limits.PERSON_ID_MESSAGE) String instructorId) {
}
