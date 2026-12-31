package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The body of {@code POST /api/workshops}. The description is optional. */
public record WorkshopCreate(
        @NotBlank @Size(max = Limits.NAME) String name,
        @Size(max = Limits.DESCRIPTION) String description) {
}
