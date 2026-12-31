package patmal.workshops.student.impl.app.report;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import patmal.workshops.api.logic.WorkshopSystem;

/**
 * Writes one line to the log with what the system holds: when the server starts, and then once in
 * every {@code report.interval}. {@code @EnableScheduling} on {@code WorkshopServer} switches it on.
 */
@Component
public class StatusReport {

    private static final Logger LOG = LogManager.getLogger(StatusReport.class);

    private final WorkshopSystem system;

    @Autowired
    public StatusReport(WorkshopSystem system) {
        this.system = system;
    }

    /** All the numbers are read under one lock, so they belong to the same moment. */
    @Scheduled(fixedRateString = "${report.interval:30s}")
    public void report() {
        int instructors;
        int workshops;
        int teams;
        int students;
        int freeStudents;
        synchronized (system) {
            instructors = system.getInstructors().size();
            workshops = system.getWorkshops().size();
            teams = system.getTeams().size();
            students = system.getStudents().size();
            freeStudents = system.getFreeStudents().size();
        }
        LOG.info("Report: instructors: {}, workshops: {}, teams: {}, students: {}, free students: {}",
                instructors, workshops, teams, students, freeStudents);
    }
}
