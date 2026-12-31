package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The body of {@code POST /api/instructors}. */
public record InstructorCreate(
        @NotNull @Pattern(regexp = Limits.PERSON_ID, message = Limits.PERSON_ID_MESSAGE) String id,
        @NotBlank @Size(max = Limits.NAME) String name,
        @NotBlank @Email @Size(max = Limits.EMAIL) String email) {
}
