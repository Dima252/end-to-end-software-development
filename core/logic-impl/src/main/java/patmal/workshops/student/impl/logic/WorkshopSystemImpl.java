package patmal.workshops.student.impl.logic;

import java.io.File;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;

/**
 * The facade of the system: it holds no rules and no data, and passes every call to one of the
 * managers (instructors, workshops, students, teams, export, import). The managers hold the
 * rules, and the repository is the only place where data is stored.
 *
 * <p>Every create operation validates its whole request before changing anything, so a rejected
 * operation leaves the system, including the id counters, exactly as it was.
 *
 * <p>Invalid operations throw {@link IllegalArgumentException}.
 *
 * <p>Unknown keys: lookups with an id that does not exist do NOT throw. {@code getX(id)} returns
 * {@code null} and {@code getStudentsOfX(id)} returns an empty list.
 *
 * <p>All returned lists are new copies, never {@code null}, and never contain duplicates.
 */
@Component
public class WorkshopSystemImpl implements WorkshopSystem {

    private final InstructorManager instructors;
    private final WorkshopManager workshops;
    private final StudentManager students;
    private final TeamManager teams;
    private final ExportManager exports;
    private final ImportManager imports;

    /**
     * Called by the Spring container only (package-private): code outside the container gets a
     * system from the container or from {@code WorkshopSystemFactory}.
     */
    @Autowired
    WorkshopSystemImpl(InstructorManager instructors, WorkshopManager workshops, StudentManager students,
                       TeamManager teams, ExportManager exports, ImportManager imports) {
        this.instructors = instructors;
        this.workshops = workshops;
        this.students = students;
        this.teams = teams;
        this.exports = exports;
        this.imports = imports;
    }

    // ---------------------------------------------------------------- creating things

    @Override
    public Instructor createInstructor(String id, String name, String email) {
        return instructors.create(id, name, email);
    }

    @Override
    public Student createStudent(String id, String name, String email) {
        return students.create(id, name, email);
    }

    @Override
    public Workshop createWorkshop(String name, String description) {
        return workshops.create(name, description);
    }

    @Override
    public void associateWorkshopWithInstructor(Instructor instructor, Workshop workshop) {
        workshops.associate(instructor, workshop);
    }

    @Override
    public Team createTeam(String name, Workshop workshop, List<String> members) {
        return teams.create(name, workshop, members);
    }

    // ---------------------------------------------------------------- querying

    @Override
    public List<Instructor> getInstructors() {
        return instructors.getAll();
    }

    @Override
    public Instructor getInstructor(String id) {
        return instructors.get(id);
    }

    @Override
    public List<Student> getStudents() {
        return students.getAll();
    }

    @Override
    public Student getStudent(String id) {
        return students.get(id);
    }

    @Override
    public List<Workshop> getWorkshops() {
        return workshops.getAll();
    }

    @Override
    public Workshop getWorkshop(Integer id) {
        return workshops.get(id);
    }

    @Override
    public List<Team> getTeams() {
        return teams.getAll();
    }

    @Override
    public Team getTeam(Integer id) {
        return teams.get(id);
    }

    @Override
    public List<Student> getFreeStudents() {
        return students.getFree();
    }

    @Override
    public List<Student> getStudentsOfInstructor(String instructorId) {
        return teams.getStudentsOfInstructor(instructorId);
    }

    @Override
    public List<Student> getStudentsOfWorkshop(Integer workshopId) {
        return teams.getStudentsOfWorkshop(workshopId);
    }

    // ---------------------------------------------------------------- export

    @Override
    public void exportInstructorsDataToJson(File targetFileName) {
        exports.exportInstructors(targetFileName);
    }

    @Override
    public void exportStudentsDataToJson(File targetFileName) {
        exports.exportStudents(targetFileName);
    }

    @Override
    public void exportTeamsDataToJson(File targetFileName) {
        exports.exportTeams(targetFileName);
    }

    // ---------------------------------------------------------------- import

    @Override
    public List<Student> importStudentDataFromFile(File source) {
        return imports.importStudents(source);
    }
}
