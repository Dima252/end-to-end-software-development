package patmal.workshops.student.impl;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.student.impl.logic.WorkshopSystemImpl;

/**
 * The bridge for code that works with the API only, such as the course tester: it hands out a
 * {@link WorkshopSystem} without the caller knowing how the system is built.
 *
 * <p>Every call returns a new, empty system with its own data. Nothing is kept in a static field.
 */
public final class WorkshopSystemFactory {

    private WorkshopSystemFactory() {
    }

    public static WorkshopSystem create() {
        return new WorkshopSystemImpl();
    }
}
