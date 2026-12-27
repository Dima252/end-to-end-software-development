package patmal.workshops.student.impl.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Person;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.WorkshopSystemFactory;
import patmal.workshops.student.impl.exception.ConflictException;
import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.exception.RuleViolationException;

/**
 * The additions of EX4: preferences, deleting, the kind of every failure, and the limits for
 * persons. Instructor i1 teaches java and web, i2 teaches databases; s1 to s6 exist and are free.
 */
class Ex4OperationsTest {

    private WorkshopSystem system;
    private Instructor i1;
    private Instructor i2;
    private Workshop java;
    private Workshop web;
    private Workshop databases;

    @BeforeEach
    void createSystem() {
        system = WorkshopSystemFactory.create();
        i1 = system.createInstructor("i1", "I1", "i1@example.com");
        i2 = system.createInstructor("i2", "I2", "i2@example.com");
        java = system.createWorkshop("Java", null);
        web = system.createWorkshop("Web", null);
        databases = system.createWorkshop("Databases", null);
        system.associateWorkshopWithInstructor(i1, java);
        system.associateWorkshopWithInstructor(i1, web);
        system.associateWorkshopWithInstructor(i2, databases);
        for (String id : List.of("s1", "s2", "s3", "s4", "s5", "s6")) {
            system.createStudent(id, id, id + "@example.com");
        }
    }

    // ---------------------------------------------------------------- preferences

    @Test
    @DisplayName("preferences are seen from both sides, and a new list replaces the old one")
    void preferences() {
        assertEquals(List.of(), system.getStudent("s1").getPreferredWorkshopIds(), "none at first");

        assertSame(system.getStudent("s1"), system.updateStudentPreferences("s1", List.of(3, 1)));
        system.updateStudentPreferences("s2", List.of(1));
        assertEquals(List.of(3, 1), system.getStudent("s1").getPreferredWorkshopIds());
        assertEquals(List.of("s1", "s2"), ids(system.getStudentsInterestedInWorkshop(1)));
        assertEquals(List.of("s1"), ids(system.getStudentsInterestedInWorkshop(3)));

        system.updateStudentPreferences("s1", List.of(2));
        assertEquals(List.of("s2"), ids(system.getStudentsInterestedInWorkshop(1)), "s1 left");
        system.updateStudentPreferences("s1", List.of());
        assertEquals(List.of(), system.getStudentsInterestedInWorkshop(2), "cleared");
    }

    @Test
    @DisplayName("preferences are not enforced, and can change while the student is in a team")
    void preferencesAreNotEnforced() {
        system.updateStudentPreferences("s1", List.of(3));
        Team team = system.createTeam("T", java, List.of("s1"));

        system.updateStudentPreferences("s1", List.of(2));

        assertEquals(List.of("s1"), ids(team.getStudents()));
        assertEquals(List.of("s1"), ids(system.getStudentsInterestedInWorkshop(2)));
    }

    @Test
    @DisplayName("a rejected change of preferences changes nothing")
    void rejectedPreferences() {
        system.updateStudentPreferences("s1", List.of(1));

        assertKind(NotFoundException.class, () -> system.updateStudentPreferences("s1", List.of(2, 99)));
        assertKind(NotFoundException.class, () -> system.updateStudentPreferences("nope", List.of(1)));
        assertKind(IllegalArgumentException.class, () -> system.updateStudentPreferences("s1", List.of(2, 2)));
        assertKind(IllegalArgumentException.class, () -> system.updateStudentPreferences("s1", null));
        assertKind(IllegalArgumentException.class,
                () -> system.updateStudentPreferences("s1", Arrays.asList(2, null)));
        assertKind(IllegalArgumentException.class, () -> system.updateStudentPreferences(null, List.of(1)));

        assertEquals(List.of(1), system.getStudent("s1").getPreferredWorkshopIds());
        assertEquals(List.of(), system.getStudentsInterestedInWorkshop(99), "unknown workshop: empty");
        assertEquals(List.of(), system.getStudentsInterestedInWorkshop(null), "null: empty");
    }

    @Test
    @DisplayName("the returned preferences are a copy")
    void preferencesAreCopied() {
        List<Integer> request = new ArrayList<>(List.of(1));
        system.updateStudentPreferences("s1", request);
        request.add(2);
        system.getStudent("s1").getPreferredWorkshopIds().clear();

        assertEquals(List.of(1), system.getStudent("s1").getPreferredWorkshopIds());
    }

    // ---------------------------------------------------------------- deleting

    @Test
    @DisplayName("deleting a team frees its students and the instructor's capacity; its id is not reused")
    void deleteTeam() {
        system.createTeam("T1", java, List.of("s1", "s2", "s3"));
        system.createTeam("T2", web, List.of("s4", "s5"));
        assertKind(RuleViolationException.class, () -> system.createTeam("T3", web, List.of("s6")));

        system.deleteTeam(2);

        assertNull(system.getTeam(2));
        assertEquals(List.of("s4", "s5", "s6"), ids(system.getFreeStudents()));
        assertNull(system.getStudent("s4").getInstructor());
        assertEquals(List.of(), system.getStudent("s4").getTeamMates());
        assertEquals(List.of("s1", "s2", "s3"), ids(system.getStudentsOfInstructor("i1")));
        assertSame(web, system.getWorkshop(2), "the workshop stays");
        assertSame(i1, web.getInstructor(), "with its instructor");
        assertEquals(3, system.createTeam("T3", web, List.of("s4", "s6")).getId(), "id 2 is not reused");
    }

    @Test
    @DisplayName("deleting a workshop deletes its teams and leaves instructor and preferences without it")
    void deleteWorkshop() {
        system.createTeam("T1", java, List.of("s1", "s2"));
        system.createTeam("T2", java, List.of("s3"));
        system.createTeam("T3", web, List.of("s4"));
        system.updateStudentPreferences("s4", List.of(1, 3));
        system.updateStudentPreferences("s5", List.of(1));

        system.deleteWorkshop(1);

        assertNull(system.getWorkshop(1));
        assertNull(system.getTeam(1));
        assertNull(system.getTeam(2));
        assertEquals(1, system.getTeams().size(), "the team of the other workshop stays");
        assertEquals(List.of("s1", "s2", "s3", "s5", "s6"), ids(system.getFreeStudents()));
        assertEquals(6, system.getStudents().size(), "no student is deleted");
        assertEquals(List.of(web), i1.getWorkshops());
        assertSame(i1, system.getInstructor("i1"), "the instructor stays");
        assertEquals(List.of("s4"), ids(system.getStudentsOfInstructor("i1")));
        assertEquals(List.of(3), system.getStudent("s4").getPreferredWorkshopIds());
        assertEquals(List.of(), system.getStudent("s5").getPreferredWorkshopIds());
        assertEquals(List.of(), system.getStudentsInterestedInWorkshop(1));
        assertEquals(4, system.createWorkshop("New", null).getId(), "id 1 is not reused");
    }

    @Test
    @DisplayName("the id of the last workshop and team is not reused either, and a workshop without instructor can go")
    void deleteTheLast() {
        system.createWorkshop("Lonely", null);
        system.createTeam("T1", java, List.of("s1"));
        system.deleteWorkshop(4);
        system.deleteTeam(1);

        assertEquals(5, system.createWorkshop("Next", null).getId());
        assertEquals(2, system.createTeam("T2", java, List.of("s1")).getId());
    }

    @Test
    @DisplayName("a deleted or unknown id is not found; a deleted workshop cannot be used any more")
    void deleteUnknown() {
        system.createTeam("T1", java, List.of("s1"));
        system.deleteTeam(1);
        system.deleteWorkshop(1);

        assertKind(NotFoundException.class, () -> system.deleteTeam(1));
        assertKind(NotFoundException.class, () -> system.deleteWorkshop(1));
        assertKind(IllegalArgumentException.class, () -> system.deleteTeam(null));
        assertKind(IllegalArgumentException.class, () -> system.deleteWorkshop(null));
        assertKind(NotFoundException.class, () -> system.createTeam("T", java, List.of("s1")));
        assertKind(NotFoundException.class, () -> system.associateWorkshopWithInstructor(i1, java));
        assertKind(NotFoundException.class, () -> system.updateStudentPreferences("s1", List.of(1)));
    }

    // ---------------------------------------------------------------- the kind of every failure

    @Test
    @DisplayName("a taken id is a conflict")
    void takenIds() {
        assertKind(ConflictException.class, () -> system.createStudent("s1", "Other", "o@example.com"));
        assertKind(ConflictException.class, () -> system.createInstructor("i1", "Other", "o@example.com"));
        assertKind(IllegalArgumentException.class, () -> system.createStudent("s1", "Other", "nope"));
    }

    @Test
    @DisplayName("createTeam: wrong input, then unknown ids, then conflicts, then the rules")
    void createTeamOrderOfChecks() {
        Workshop noInstructor = system.createWorkshop("New", null);
        system.createTeam("Busy", databases, List.of("s1"));

        assertKind(IllegalArgumentException.class,
                () -> system.createTeam("T", java, List.of("s2", "s2", "nope", "s1")));
        assertKind(IllegalArgumentException.class, () -> system.createTeam("T", java, Arrays.asList("s2", null)));
        assertKind(IllegalArgumentException.class, () -> system.createTeam("T", null, List.of("s2")));
        assertKind(IllegalArgumentException.class, () -> system.createTeam("T", java, null));
        assertKind(NotFoundException.class, () -> system.createTeam("T", java, List.of("s1", "s2", "s3", "nope")));
        assertKind(ConflictException.class, () -> system.createTeam("T", java, List.of("s2", "s3", "s4", "s1")));
        assertKind(ConflictException.class, () -> system.createTeam("T", noInstructor, List.of("s1")));
        assertKind(RuleViolationException.class, () -> system.createTeam("T", java, List.of("s2", "s3", "s4", "s5")));
        assertKind(RuleViolationException.class, () -> system.createTeam("T", java, List.of()));
        assertKind(RuleViolationException.class, () -> system.createTeam("T", noInstructor, List.of("s2")));

        assertEquals(2, system.createTeam("Ok", java, List.of("s2")).getId(), "no id was used up");
    }

    // ---------------------------------------------------------------- the limits for persons

    @ParameterizedTest(name = "id [{0}] is rejected")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a b", "bad!", "é", "a\n", "123456789012345678901234567890123456789012345678901"})
    void invalidIds(String id) {
        assertKind(IllegalArgumentException.class, () -> system.createStudent(id, "Name", "a@example.com"));
        assertKind(IllegalArgumentException.class, () -> system.createInstructor(id, "Name", "a@example.com"));
        assertEquals(6, system.getStudents().size());
        assertEquals(2, system.getInstructors().size());
    }

    @Test
    @DisplayName("an id of 50 and a name of 100 characters are accepted, a longer or blank name is not")
    void limitsAreInclusive() {
        assertNotNull(system.createStudent("A-_9" + "x".repeat(46), "n".repeat(100), "a@example.com"));

        for (String name : Arrays.asList(null, "", "  ", "n".repeat(101))) {
            assertKind(IllegalArgumentException.class, () -> system.createStudent("ok", name, "a@example.com"));
            assertKind(IllegalArgumentException.class, () -> system.createInstructor("ok", name, "a@example.com"));
        }
        assertNull(system.getStudent("ok"));
    }

    // ---------------------------------------------------------------- concurrency

    @Test
    @DisplayName("parallel requests: every workshop gets its own id and none is lost")
    void parallelRequests() throws Exception {
        int threads = 8;
        int perThread = 5000;
        // All threads start together, and nothing in the loop is logged: a slow log would line the
        // threads up and hide a missing lock.
        CyclicBarrier start = new CyclicBarrier(threads);
        Callable<Set<Integer>> client = () -> {
            Set<Integer> ids = new HashSet<>();
            start.await();
            for (int i = 0; i < perThread; i++) {
                ids.add(system.createWorkshop("W", null).getId());
            }
            return ids;
        };

        Set<Integer> allIds = new HashSet<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (Future<Set<Integer>> result : pool.invokeAll(Collections.nCopies(threads, client))) {
                allIds.addAll(result.get());
            }
        }

        assertEquals(threads * perThread, allIds.size(), "different ids");
        assertEquals(3 + threads * perThread, system.getWorkshops().size(), "workshops stored");
        assertNotNull(system.getWorkshop(3 + threads * perThread), "ids without gaps");
    }

    /** Exactly this class: a plain IllegalArgumentException must not be one of our subclasses. */
    private static void assertKind(Class<? extends IllegalArgumentException> kind, Executable request) {
        assertEquals(kind, assertThrows(IllegalArgumentException.class, request).getClass());
    }

    private static List<String> ids(List<? extends Person> people) {
        List<String> ids = new ArrayList<>();
        for (Person person : people) {
            ids.add(person.getId());
        }
        return ids;
    }
}
