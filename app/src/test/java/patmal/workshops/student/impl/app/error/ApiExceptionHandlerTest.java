package patmal.workshops.student.impl.app.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

/** The one answer that no request can provoke on a working server. */
class ApiExceptionHandlerTest {

    @Test
    @DisplayName("an unexpected exception is 500, and its text stays on the server")
    void unexpected() {
        ResponseEntity<Object> answer = new ApiExceptionHandler().unexpected(
                new IllegalStateException("secret"), new ServletWebRequest(new MockHttpServletRequest("GET", "/api/teams")));

        assertEquals(500, answer.getStatusCode().value());
        ProblemDetail problem = (ProblemDetail) answer.getBody();
        assertEquals(500, problem.getStatus());
        assertFalse(problem.toString().contains("secret"));
    }
}
