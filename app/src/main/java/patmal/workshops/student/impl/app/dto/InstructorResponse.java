package patmal.workshops.student.impl.app.dto;

import java.util.List;

/** An instructor, with the ids of the workshops in the order they were associated. */
public record InstructorResponse(String id, String name, String email, List<Integer> workshopIds) {
}
