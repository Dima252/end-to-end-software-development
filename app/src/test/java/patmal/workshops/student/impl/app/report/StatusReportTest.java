package patmal.workshops.student.impl.app.report;

import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Workshop;

/** The scheduled report (bonus 8.1), with a short interval and a system of its own. */
@SpringBootTest(properties = "report.interval=200ms")
@ExtendWith(OutputCaptureExtension.class)
class StatusReportTest {

    @Autowired
    private WorkshopSystem system;

    @Test
    @DisplayName("the report is written again and again, with the current numbers")
    void repeatedReport(CapturedOutput output) {
        Workshop workshop = system.createWorkshop("Java", null);
        system.createWorkshop("Maven", null);
        system.associateWorkshopWithInstructor(system.createInstructor("i1", "Ina", "ina@univ.edu"), workshop);
        for (String id : List.of("s1", "s2", "s3", "s4", "s5")) {
            system.createStudent(id, "Somebody", "s@univ.edu");
        }
        system.createTeam("T", workshop, List.of("s1", "s2"));

        String line = "Report: instructors: 1, workshops: 2, teams: 1, students: 5, free students: 3";
        await().atMost(Duration.ofSeconds(10)).until(() -> output.getOut().split(line, -1).length - 1 >= 2);
    }
}
