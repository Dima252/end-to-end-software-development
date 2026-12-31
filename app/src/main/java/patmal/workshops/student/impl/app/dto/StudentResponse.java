package patmal.workshops.student.impl.app.dto;

import java.util.List;

/** A student. The three team fields are null, and {@code teamMateIds} is empty, for a free student. */
public record StudentResponse(String id, String name, String email, Integer teamId, String teamName,
                              String instructorId, List<String> teamMateIds, List<Integer> preferredWorkshopIds) {
}
