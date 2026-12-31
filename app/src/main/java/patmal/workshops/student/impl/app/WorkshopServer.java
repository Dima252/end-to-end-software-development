package patmal.workshops.student.impl.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The workshop server: starts Spring Boot with its embedded web server and keeps running.
 *
 * <p>The scan starts at the base package and not at this one, so that the managers and the
 * repository of {@code logic-impl} are found as well.
 *
 * <p>Scheduling is switched on here and not in {@code logic-impl}: only the server writes the report,
 * not every system of the bridge.
 *
 * <pre>java -jar workshop-server.jar [--spring.profiles.active=dev] [--team.max-students=2]</pre>
 */
@SpringBootApplication(scanBasePackages = "patmal.workshops.student.impl")
@EnableScheduling
public class WorkshopServer {

    public static void main(String[] args) {
        SpringApplication.run(WorkshopServer.class, args);
    }
}
