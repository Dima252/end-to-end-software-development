package patmal.workshops.student.impl.logic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.annotation.PostConstruct;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;
import patmal.workshops.student.impl.repository.WorkshopRepository;

/**
 * The rules for teams: creating them, and answering the questions that go through teams (the
 * students of a workshop or of an instructor).
 *
 * <p>A team registers only to a workshop that has an instructor, has between
 * {@code minTeamSize} and {@code maxTeamSize} students, and may not take its instructor over
 * {@code maxStudentsPerInstructor} students, counted over all the instructor's workshops.
 */
@Component
class TeamManager {

    private static final Logger LOG = LogManager.getLogger(TeamManager.class);

    private final WorkshopRepository repository;
    private final WorkshopManager workshops;
    private final int minTeamSize;
    private final int maxTeamSize;
    private final int maxStudentsPerInstructor;

    @Autowired
    TeamManager(WorkshopRepository repository, WorkshopManager workshops,
                @Value("${team.min-students:1}") int minTeamSize,
                @Value("${team.max-students:3}") int maxTeamSize,
                @Value("${instructor.max-students:5}") int maxStudentsPerInstructor) {
        this.repository = repository;
        this.workshops = workshops;
        this.minTeamSize = minTeamSize;
        this.maxTeamSize = maxTeamSize;
        this.maxStudentsPerInstructor = maxStudentsPerInstructor;
    }

    /**
     * Called by the container once the settings are injected. Settings that make no sense stop
     * the container from starting, so no system can run with them.
     */
    @PostConstruct
    void checkSettings() {
        if (minTeamSize < 1) {
            throw new IllegalStateException("team.min-students must be at least 1, is " + minTeamSize);
        }
        if (maxTeamSize < minTeamSize) {
            throw new IllegalStateException("team.max-students (" + maxTeamSize
                    + ") must not be smaller than team.min-students (" + minTeamSize + ")");
        }
        if (maxStudentsPerInstructor < minTeamSize) {
            throw new IllegalStateException("instructor.max-students (" + maxStudentsPerInstructor
                    + ") must not be smaller than team.min-students (" + minTeamSize + "), or no team could register");
        }
        LOG.info("Team settings: {} to {} students per team, at most {} students per instructor",
                minTeamSize, maxTeamSize, maxStudentsPerInstructor);
    }

    Team create(String name, Workshop workshop, List<String> members) {
        try {
            WorkshopImpl knownWorkshop = workshops.resolve(workshop);
            Instructor instructor = knownWorkshop.getInstructor();
            if (instructor == null) {
                throw new IllegalArgumentException(
                        "Workshop " + knownWorkshop.getId() + " has no instructor, so no team can register to it");
            }
            Validation.requireNonNull(members, "Team members");
            if (members.size() < minTeamSize || members.size() > maxTeamSize) {
                throw new IllegalArgumentException("A team must have between " + minTeamSize + " and "
                        + maxTeamSize + " students, got " + members.size());
            }

            // Validate all members before changing anything.
            List<StudentImpl> teamStudents = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (String studentId : members) {
                if (!seen.add(studentId)) {
                    throw new IllegalArgumentException("Student '" + studentId + "' is listed more than once");
                }
                StudentImpl student = repository.findStudent(studentId);
                if (student == null) {
                    throw new IllegalArgumentException("Student '" + studentId + "' does not exist");
                }
                if (!student.isFree()) {
                    throw new IllegalArgumentException(
                            "Student '" + studentId + "' is already in team '" + student.getTeamName() + "'");
                }
                teamStudents.add(student);
            }

            // The new members are free, so none of them is counted among the instructor's students yet.
            int instructorStudents = getStudentsOfInstructor(instructor.getId()).size() + teamStudents.size();
            if (instructorStudents > maxStudentsPerInstructor) {
                throw new IllegalArgumentException("Instructor '" + instructor.getId() + "' would have "
                        + instructorStudents + " students, the maximum is " + maxStudentsPerInstructor);
            }

            // Everything is valid - only now take an id and apply the change.
            TeamImpl team = new TeamImpl(repository.nextTeamId(), name, knownWorkshop);
            for (StudentImpl student : teamStudents) {
                team.addStudent(student);
            }
            repository.saveTeam(team);
            LOG.info("Created team {} '{}' in workshop {} with {} student(s)",
                    team.getId(), name, knownWorkshop.getId(), teamStudents.size());
            return team;
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected createTeam: {}", e.getMessage());
            throw e;
        }
    }

    List<Team> getAll() {
        return new ArrayList<>(repository.findAllTeams());
    }

    /** Returns null for an unknown id. */
    Team get(Integer id) {
        return repository.findTeam(id);
    }

    /**
     * Returns an empty list for an unknown instructor id. The workshops are visited in creation
     * order (not in the order they were assigned to the instructor), like everywhere else.
     */
    List<Student> getStudentsOfInstructor(String instructorId) {
        Instructor instructor = repository.findInstructor(instructorId);
        if (instructor == null) {
            return new ArrayList<>();
        }
        Set<Student> result = new LinkedHashSet<>();
        for (WorkshopImpl workshop : repository.findAllWorkshops()) {
            if (instructor.equals(workshop.getInstructor())) {
                result.addAll(getStudentsOfWorkshop(workshop.getId()));
            }
        }
        return new ArrayList<>(result);
    }

    /** Returns an empty list for an unknown workshop id. */
    List<Student> getStudentsOfWorkshop(Integer workshopId) {
        Set<Student> result = new LinkedHashSet<>();
        if (workshopId == null) {
            return new ArrayList<>(result);
        }
        for (TeamImpl team : repository.findAllTeams()) {
            if (workshopId.equals(team.getWorkshop().getId())) {
                result.addAll(team.getStudents());
            }
        }
        return new ArrayList<>(result);
    }
}
