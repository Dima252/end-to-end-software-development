package patmal.workshops.student.impl.logic;

import java.util.ArrayList;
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
import patmal.workshops.student.impl.exception.ConflictException;
import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.exception.RuleViolationException;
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

    /**
     * The whole request is checked before anything changes, in this order: wrong input, unknown ids,
     * conflicts with existing data, and last the rules. So a request with several problems is always
     * rejected with the same kind of failure.
     */
    Team create(String name, Workshop workshop, List<String> members) {
        try {
            Validation.requireNonNull(workshop, "Workshop");
            Validation.requireDistinct(members, "Team members");

            WorkshopImpl knownWorkshop = workshops.resolve(workshop);
            List<StudentImpl> teamStudents = new ArrayList<>();
            for (String studentId : members) {
                StudentImpl student = repository.findStudent(studentId);
                if (student == null) {
                    throw new NotFoundException("Student '" + studentId + "' does not exist");
                }
                teamStudents.add(student);
            }

            for (StudentImpl student : teamStudents) {
                if (!student.isFree()) {
                    throw new ConflictException("Student '" + student.getId() + "' is already in team '"
                            + student.getTeamName() + "'");
                }
            }

            checkRules(knownWorkshop, teamStudents.size());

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

    private void checkRules(WorkshopImpl workshop, int newStudents) {
        if (newStudents < minTeamSize || newStudents > maxTeamSize) {
            throw new RuleViolationException("A team must have between " + minTeamSize + " and "
                    + maxTeamSize + " students, got " + newStudents);
        }
        Instructor instructor = workshop.getInstructor();
        if (instructor == null) {
            throw new RuleViolationException(
                    "Workshop " + workshop.getId() + " has no instructor, so no team can register to it");
        }
        // The new members are free, so none of them is counted among the instructor's students yet.
        int instructorStudents = getStudentsOfInstructor(instructor.getId()).size() + newStudents;
        if (instructorStudents > maxStudentsPerInstructor) {
            throw new RuleViolationException("Instructor '" + instructor.getId() + "' would have "
                    + instructorStudents + " students, the maximum is " + maxStudentsPerInstructor);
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
