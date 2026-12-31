package patmal.workshops.student.impl.app.dto;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Person;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;

/**
 * Copies model objects into response DTOs, where objects refer to each other by id only.
 *
 * <p>The model objects are live, so the caller must hold the lock of the system while mapping.
 */
@Component
public class DtoMapper {

    public InstructorResponse toResponse(Instructor instructor) {
        List<Integer> workshopIds = new ArrayList<>();
        for (Workshop workshop : instructor.getWorkshops()) {
            workshopIds.add(workshop.getId());
        }
        return new InstructorResponse(instructor.getId(), instructor.getName(), instructor.getEmail(), workshopIds);
    }

    public WorkshopResponse toResponse(Workshop workshop) {
        return new WorkshopResponse(workshop.getId(), workshop.getName(), workshop.getDescription(),
                idOf(workshop.getInstructor()));
    }

    public StudentResponse toResponse(Student student) {
        // The Student interface knows only the name of the team, and names are not unique.
        TeamImpl team = ((StudentImpl) student).getTeam();
        return new StudentResponse(student.getId(), student.getName(), student.getEmail(),
                team == null ? null : team.getId(), student.getTeamName(), idOf(student.getInstructor()),
                idsOf(student.getTeamMates()), student.getPreferredWorkshopIds());
    }

    public TeamResponse toResponse(Team team) {
        return new TeamResponse(team.getId(), team.getName(), team.getWorkshop().getId(), idsOf(team.getStudents()));
    }

    public PageResponse<StudentResponse> toStudentPage(List<Student> students) {
        return PageResponse.of(students.stream().map(this::toResponse).toList());
    }

    private static String idOf(Person person) {
        return person == null ? null : person.getId();
    }

    private static List<String> idsOf(List<Student> students) {
        List<String> ids = new ArrayList<>();
        for (Student student : students) {
            ids.add(student.getId());
        }
        return ids;
    }
}
