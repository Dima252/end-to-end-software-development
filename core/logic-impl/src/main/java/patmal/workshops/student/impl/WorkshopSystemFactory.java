package patmal.workshops.student.impl;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.student.impl.config.WorkshopSystemConfig;

/**
 * The bridge for code that works with the API only and knows nothing about Spring, such as the
 * course tester: it hands out a {@link WorkshopSystem} without the caller knowing how the system
 * is built.
 *
 * <p>Every call starts a new Spring container and returns the system bean from it, so every
 * system is new, empty and has its own data. Nothing is kept in a static field.
 */
public final class WorkshopSystemFactory {

    private WorkshopSystemFactory() {
    }

    public static WorkshopSystem create() {
        AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(WorkshopSystemConfig.class);
        // The caller gets no Spring type and cannot close the container; it is closed (and its
        // beans' shutdown callbacks run) when the JVM exits.
        context.registerShutdownHook();
        return context.getBean(WorkshopSystem.class);
    }
}
