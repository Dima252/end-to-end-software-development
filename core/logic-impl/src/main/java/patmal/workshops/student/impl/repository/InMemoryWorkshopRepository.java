package patmal.workshops.student.impl.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.annotation.PreDestroy;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Repository;

import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

/**
 * Keeps the data of one system in memory. The maps are insertion ordered, so every list comes
 * back in creation order.
 *
 * <p>Package-private: only the Spring container creates it, and the managers can see nothing but
 * the {@link WorkshopRepository} interface. One container holds one repository, so every system
 * has its own data.
 */
@Repository
class InMemoryWorkshopRepository implements WorkshopRepository {

    private static final Logger LOG = LogManager.getLogger(InMemoryWorkshopRepository.class);

    private final Map<String, InstructorImpl> instructors = new LinkedHashMap<>();
    private final Map<String, StudentImpl> students = new LinkedHashMap<>();
    private final Map<Integer, WorkshopImpl> workshops = new LinkedHashMap<>();
    private final Map<Integer, TeamImpl> teams = new LinkedHashMap<>();

    private int nextWorkshopId = 1;
    private int nextTeamId = 1;

    // ---------------------------------------------------------------- instructors

    @Override
    public void saveInstructor(InstructorImpl instructor) {
        instructors.put(instructor.getId(), instructor);
    }

    @Override
    public InstructorImpl findInstructor(String id) {
        return id == null ? null : instructors.get(id);
    }

    @Override
    public List<InstructorImpl> findAllInstructors() {
        return new ArrayList<>(instructors.values());
    }

    // ---------------------------------------------------------------- students

    @Override
    public void saveStudent(StudentImpl student) {
        students.put(student.getId(), student);
    }

    @Override
    public StudentImpl findStudent(String id) {
        return id == null ? null : students.get(id);
    }

    @Override
    public List<StudentImpl> findAllStudents() {
        return new ArrayList<>(students.values());
    }

    // ---------------------------------------------------------------- workshops

    @Override
    public int nextWorkshopId() {
        return nextWorkshopId++;
    }

    @Override
    public void saveWorkshop(WorkshopImpl workshop) {
        workshops.put(workshop.getId(), workshop);
    }

    @Override
    public WorkshopImpl findWorkshop(Integer id) {
        return id == null ? null : workshops.get(id);
    }

    @Override
    public List<WorkshopImpl> findAllWorkshops() {
        return new ArrayList<>(workshops.values());
    }

    @Override
    public void deleteWorkshop(Integer id) {
        workshops.remove(id);
    }

    // ---------------------------------------------------------------- teams

    @Override
    public int nextTeamId() {
        return nextTeamId++;
    }

    @Override
    public void saveTeam(TeamImpl team) {
        teams.put(team.getId(), team);
    }

    @Override
    public TeamImpl findTeam(Integer id) {
        return id == null ? null : teams.get(id);
    }

    @Override
    public List<TeamImpl> findAllTeams() {
        return new ArrayList<>(teams.values());
    }

    @Override
    public void deleteTeam(Integer id) {
        teams.remove(id);
    }

    // ---------------------------------------------------------------- lifecycle

    /** Called by the container when it closes: what the system held at that moment. */
    @PreDestroy
    void logContentsOnClose() {
        LOG.info("System closing with students: {}, teams: {}, workshops: {}",
                students.size(), teams.size(), workshops.size());
    }
}
