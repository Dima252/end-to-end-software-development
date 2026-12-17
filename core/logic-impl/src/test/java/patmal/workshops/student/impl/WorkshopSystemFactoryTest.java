package patmal.workshops.student.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import patmal.workshops.api.logic.WorkshopSystem;

/** The bridge hands out a new, empty and independent system on every call. */
class WorkshopSystemFactoryTest {

    @Test
    @DisplayName("every call returns a new, empty system")
    void newEmptySystem() {
        WorkshopSystem first = WorkshopSystemFactory.create();
        WorkshopSystem second = WorkshopSystemFactory.create();

        assertNotSame(first, second, "different instances");
        assertTrue(second.getStudents().isEmpty(), "no students");
        assertTrue(second.getWorkshops().isEmpty(), "no workshops");
    }

    @Test
    @DisplayName("two systems never see each other's data, and each counts its own ids")
    void independentSystems() {
        WorkshopSystem first = WorkshopSystemFactory.create();
        first.createStudent("s1", "Alice", "alice@students.edu");
        first.createWorkshop("Java", "Java basics");

        WorkshopSystem second = WorkshopSystemFactory.create();
        second.createStudent("s2", "Bob", "bob@students.edu");

        assertNull(second.getStudent("s1"), "s1 only in the first system");
        assertNull(first.getStudent("s2"), "s2 only in the second system");
        assertEquals(1, second.createWorkshop("Maven", "Builds").getId(), "own workshop ids");
        assertEquals(1, first.getStudents().size(), "first system unchanged");
    }
}
