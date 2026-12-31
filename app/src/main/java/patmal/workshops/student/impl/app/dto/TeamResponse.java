package patmal.workshops.student.impl.app.dto;

import java.util.List;

/** A team, with the ids of its workshop and its students. */
public record TeamResponse(Integer id, String name, Integer workshopId, List<String> studentIds) {
}
