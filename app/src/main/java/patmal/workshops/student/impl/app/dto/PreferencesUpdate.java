package patmal.workshops.student.impl.app.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

import org.hibernate.validator.constraints.UniqueElements;

/** The body of {@code PUT /api/students/{id}/preferences}. An empty list removes all the preferences. */
public record PreferencesUpdate(
        @NotNull @UniqueElements(message = "must not contain the same id twice")
        List<@NotNull Integer> workshopIds) {
}
