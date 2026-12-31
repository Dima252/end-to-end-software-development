package patmal.workshops.student.impl.app;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** The Actuator requirements of the guide (5.9), against a server on a random free port. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ActuatorTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    @DisplayName("health answers UP")
    void health() {
        assertEquals("UP", get("/actuator/health").path("status").asText());
    }

    @Test
    @DisplayName("info has the name of the server and the version of the Maven project")
    void info() {
        JsonNode app = get("/actuator/info").path("app");

        assertEquals("workshop-server", app.path("name").asText());
        String version = app.path("version").asText();
        assertTrue(version.matches("\\d+\\.\\d+.*"), "filled in by the build, is '" + version + "'");
    }

    @Test
    @DisplayName("the number of handled requests grows with every request")
    void requestCount() {
        get("/actuator/health");
        await().atMost(Duration.ofSeconds(5)).until(() -> http.getForEntity(
                "/actuator/metrics/http.server.requests?tag=uri:/actuator/health", String.class).getStatusCode() == HttpStatus.OK);
        double before = handledRequests();

        get("/actuator/health");
        get("/actuator/health");

        // A request is counted just after its answer is sent, so the number may lag for a moment.
        await().atMost(Duration.ofSeconds(5)).until(() -> handledRequests() >= before + 2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator", "/actuator/env", "/actuator/beans", "/actuator/loggers"})
    @DisplayName("nothing else is exposed")
    void notExposed(String path) {
        assertEquals(HttpStatus.NOT_FOUND, http.getForEntity(path, String.class).getStatusCode());
    }

    /** Only the health requests, because reading the metric is itself a counted request. */
    private double handledRequests() {
        for (JsonNode measurement : get("/actuator/metrics/http.server.requests?tag=uri:/actuator/health").path("measurements")) {
            if ("COUNT".equals(measurement.path("statistic").asText())) {
                return measurement.path("value").asDouble();
            }
        }
        throw new AssertionError("http.server.requests has no COUNT");
    }

    private JsonNode get(String path) {
        ResponseEntity<JsonNode> answer = http.getForEntity(path, JsonNode.class);
        assertEquals(HttpStatus.OK, answer.getStatusCode(), path);
        return answer.getBody();
    }
}
