package patmal.workshops.student.impl.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** The generated API description and its page (bonus 8.2). */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ApiDocsTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    @DisplayName("the description has the paths of the controllers")
    void description() {
        ResponseEntity<JsonNode> answer = http.getForEntity("/v3/api-docs", JsonNode.class);

        assertEquals(HttpStatus.OK, answer.getStatusCode());
        JsonNode paths = answer.getBody().path("paths");
        assertTrue(paths.path("/api/workshops/{id}").has("delete"), paths.toString());
        assertTrue(paths.path("/api/students/import").has("post"), paths.toString());
    }

    @Test
    @DisplayName("the interactive page answers")
    void page() {
        // The address redirects to the page itself, and the client follows.
        ResponseEntity<String> answer = http.getForEntity("/swagger-ui.html", String.class);

        assertEquals(HttpStatus.OK, answer.getStatusCode());
        assertTrue(answer.getBody().contains("swagger-ui"), answer.getBody());
    }
}
