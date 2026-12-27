package patmal.workshops.student.impl.repository;

import java.util.List;

import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

/**
 * The only place where the data of one system is stored and found. The managers hold the rules
 * and depend on this interface only, so the storage can be replaced (for example by a database)
 * without changing them.
 *
 * <p>Lookups by an unknown or {@code null} id return {@code null}. Every {@code findAll...}
 * returns a new list, in creation order. Saving an object with an id that is already stored
 * replaces it; the managers check for duplicates before they save. Deleting removes only the
 * object itself (nothing when the id is unknown); the cascades are rules, and belong to the managers.
 *
 * <p>The ids of workshops and teams are handed out here. Each call to {@code next...Id()} uses up
 * one id, so the managers call it only after the whole request is valid. The id of a deleted object
 * is not handed out again.
 */
public interface WorkshopRepository {

    void saveInstructor(InstructorImpl instructor);

    InstructorImpl findInstructor(String id);

    List<InstructorImpl> findAllInstructors();

    void saveStudent(StudentImpl student);

    StudentImpl findStudent(String id);

    List<StudentImpl> findAllStudents();

    /** The next free workshop id (1, 2, 3, ...). */
    int nextWorkshopId();

    void saveWorkshop(WorkshopImpl workshop);

    WorkshopImpl findWorkshop(Integer id);

    List<WorkshopImpl> findAllWorkshops();

    void deleteWorkshop(Integer id);

    /** The next free team id (1, 2, 3, ...). */
    int nextTeamId();

    void saveTeam(TeamImpl team);

    TeamImpl findTeam(Integer id);

    List<TeamImpl> findAllTeams();

    void deleteTeam(Integer id);
}
