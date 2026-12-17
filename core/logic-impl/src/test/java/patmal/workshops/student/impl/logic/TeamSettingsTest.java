package patmal.workshops.student.impl.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.env.MapPropertySource;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.WorkshopSystemFactory;
import patmal.workshops.student.impl.config.WorkshopSystemConfig;

/**
 * The team settings come from application.properties and can be overridden by a property source
 * with a higher precedence (a map, or the JVM system properties). Settings that make no sense stop
 * the container from starting.
 */
class TeamSettingsTest {

    @ParameterizedTest(name = "min {0}, max {1}, per instructor {2} stops the container")
    @CsvSource({
            "0, 3, 5",   // a team needs at least one student
            "4, 3, 5",   // the minimum is larger than the maximum
            "2, 3, 1",   // no instructor could take even the smallest team
    })
    void invalidSettingsStopTheContainer(int min, int max, int perInstructor) {
        Map<String, Object> settings = Map.of(
                "team.min-students", min,
                "team.max-students", max,
                "instructor.max-students", perInstructor);

        BeanCreationException e = assertThrows(BeanCreationException.class, () -> start(settings).close());

        assertInstanceOf(IllegalStateException.class, NestedExceptionUtils.getMostSpecificCause(e),
                "our check rejected the settings");
    }

    @Test
    @DisplayName("an overridden setting replaces the value of application.properties")
    void overriddenSetting() {
        try (AnnotationConfigApplicationContext context = start(Map.of("team.max-students", 2))) {
            WorkshopSystem system = context.getBean(WorkshopSystem.class);
            Workshop w = system.createWorkshop("A", "a");
            system.associateWorkshopWithInstructor(system.createInstructor("i1", "I1", "i1@example.com"), w);
            for (String id : List.of("s1", "s2", "s3")) {
                system.createStudent(id, id, id + "@example.com");
            }

            assertThrows(IllegalArgumentException.class,
                    () -> system.createTeam("Three", w, List.of("s1", "s2", "s3")), "3 > 2");
            assertEquals(1, system.createTeam("Two", w, List.of("s1", "s2")).getId(), "2 students are fine");
        }
    }

    @Test
    @DisplayName("a JVM system property (-Dteam.max-students=2) replaces the value of application.properties")
    void systemPropertyOverridesTheFile() {
        System.setProperty("team.max-students", "2");
        try {
            WorkshopSystem system = WorkshopSystemFactory.create();
            Workshop w = system.createWorkshop("A", "a");
            system.associateWorkshopWithInstructor(system.createInstructor("i1", "I1", "i1@example.com"), w);
            for (String id : List.of("s1", "s2", "s3")) {
                system.createStudent(id, id, id + "@example.com");
            }

            assertThrows(IllegalArgumentException.class,
                    () -> system.createTeam("Three", w, List.of("s1", "s2", "s3")), "3 > 2");
            assertEquals(1, system.createTeam("Two", w, List.of("s1", "s2")).getId(), "2 students are fine");
        } finally {
            System.clearProperty("team.max-students");
        }
    }

    /** Starts a container whose settings in the map take precedence over application.properties. */
    private static AnnotationConfigApplicationContext start(Map<String, Object> settings) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test settings", settings));
        context.register(WorkshopSystemConfig.class);
        context.refresh();
        return context;
    }
}
