package patmal.workshops.student.impl.app.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.hibernate.validator.constraints.UniqueElements;

/**
 * The body of {@code POST /api/teams}. The number of students is not checked here: a wrong team size
 * is a broken rule (422) and not a wrong request (400).
 */
public record TeamCreate(
        @NotBlank @Size(max = Limits.NAME) String name,
        @NotNull Integer workshopId,
        @NotNull @UniqueElements(message = "must not contain the same id twice")
        List<@NotNull @Pattern(regexp = Limits.PERSON_ID, message = Limits.PERSON_ID_MESSAGE) String> studentIds) {
}
