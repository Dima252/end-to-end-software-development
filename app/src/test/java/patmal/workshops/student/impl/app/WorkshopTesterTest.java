package patmal.workshops.student.impl.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Runs the tester of the course (4.0) against a server on a random free port. It is started from
 * {@code lib/} as a program of its own, exactly as by hand, so it is not a Maven dependency.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class WorkshopTesterTest {

    /** Maven runs the tests in the folder of the module. */
    private static final Path TESTER = Path.of("..", "lib", "workshop-tester-4.0.jar");

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("the course tester ends with RESULT: ALL OK")
    void allOk(@TempDir Path folder) throws IOException, InterruptedException {
        assertTrue(Files.exists(TESTER), "missing " + TESTER.toAbsolutePath());
        Path report = folder.resolve("report.txt");
        // The JDK of this build: the tester needs Java 25, and another java may be first on the PATH.
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process tester = new ProcessBuilder(java, "-Dstdout.encoding=UTF-8", "-jar", TESTER.toString(),
                "http://localhost:" + port)
                .redirectErrorStream(true)
                .redirectOutput(report.toFile())
                .start();
        try {
            if (!tester.waitFor(2, TimeUnit.MINUTES)) {
                fail("The tester did not end within 2 minutes");
            }
        } finally {
            tester.destroyForcibly().waitFor();
        }

        String text = new String(Files.readAllBytes(report), StandardCharsets.UTF_8);
        assertEquals(0, tester.exitValue(), text);
        assertTrue(text.contains("RESULT: ALL OK"), text);
    }
}
