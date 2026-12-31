package patmal.workshops.student.impl.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * What the course tester does not check, or not in detail. The server is shared by all the tests, so
 * every test uses person ids of its own.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class RestApiTest {

    private static final int UNKNOWN_WORKSHOP = 987654321;

    @Autowired
    private TestRestTemplate http;

    // ---------------------------------------------------------------- validation

    @Test
    @DisplayName("a validation failure lists every wrong field in errors")
    void errorsArray() {
        JsonNode problem = expectProblem(400, post("/api/students", """
                {"id": "not ok", "name": " ", "email": "nobody"}"""));

        assertEquals(Set.of("id", "name", "email"), fieldsOf(problem));
        for (JsonNode error : problem.path("errors")) {
            assertFalse(error.path("message").asText().isBlank());
        }
        assertEquals("/api/students", problem.path("instance").asText());
    }

    @Test
    @DisplayName("a wrong element of a list is named by its position")
    void errorInsideList() {
        JsonNode problem = expectProblem(400, post("/api/teams", """
                {"name": "T", "workshopId": 1, "studentIds": ["ok", "not ok", null]}"""));

        assertEquals(Set.of("studentIds[1]", "studentIds[2]"), fieldsOf(problem));
    }

    @Test
    @DisplayName("an e-mail that only Commons Validator refuses is 400 as well")
    void strictEmail() {
        String id = newId();
        expectProblem(400, post("/api/students", person(id, "a@b")));
        expectProblem(404, get("/api/students/" + id));
    }

    @Test
    @DisplayName("the longest allowed values are accepted, one more character is 400")
    void lengths() {
        String description = "d".repeat(500);
        assertEquals(201, post("/api/workshops", workshop("n".repeat(100), description)).getStatusCode().value());
        expectProblem(400, post("/api/workshops", workshop("n".repeat(101), description)));
        expectProblem(400, post("/api/workshops", workshop("n", description + "d")));
        String longestId = (newId() + "x".repeat(50)).substring(0, 50);
        assertEquals(201, post("/api/students", person(longestId, "a@univ.edu")).getStatusCode().value());
        expectProblem(400, post("/api/students", person(longestId + "x", "a@univ.edu")));
    }

    // ---------------------------------------------------------------- strict JSON

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \"T\", \"workshopId\": 1.7, \"studentIds\": []}",
            "{\"name\": \"T\", \"workshopId\": \"1\", \"studentIds\": []}",
            "{\"name\": \"T\", \"workshopId\": 99999999999, \"studentIds\": []}",
            "{\"name\": 123, \"workshopId\": 1, \"studentIds\": []}",
            "{\"name\": \"T\", \"workshopId\": 1, \"studentIds\": [5]}",
            "{\"name\": \"T\", \"workshopId\": 1, \"studentIds\": \"s1\"}",
            "{\"name\": \"T\", \"workshopId\": 1, \"studentIds\": [], \"extra\": 1}",
            "{\"name\": \"T\", \"workshopId\": 1, \"studentIds\": []} more",
            "{\"name\": ",
            "null",
            "[]"})
    @DisplayName("JSON that is not exactly what the contract says is 400, without names of Java classes")
    void strictJson(String body) {
        JsonNode problem = expectProblem(400, post("/api/teams", body));

        String detail = problem.path("detail").asText();
        assertFalse(detail.contains("java") || detail.contains("patmal") || detail.contains("TeamCreate"), detail);
    }

    @Test
    @DisplayName("the answer names the unknown field, and the field of the wrong type")
    void jsonErrorNamesField() {
        assertTrue(expectProblem(400, post("/api/workshops", "{\"name\": \"W\", \"colour\": 1}"))
                .path("detail").asText().contains("'colour'"));
        assertTrue(expectProblem(400, post("/api/teams", "{\"studentIds\": [\"a\", 5]}"))
                .path("detail").asText().contains("'studentIds[1]'"));
    }

    // ---------------------------------------------------------------- order of the checks

    @Test
    @DisplayName("a wrong request is 400 even when it also names unknown ids")
    void wrongRequestBeforeUnknownId() {
        expectProblem(400, post("/api/teams", team(UNKNOWN_WORKSHOP, "x", "x")));
        expectProblem(400, put("/api/students/nobody/preferences", "{\"workshopIds\": [1, 1]}"));
        expectProblem(400, put("/api/workshops/" + UNKNOWN_WORKSHOP + "/instructor", "{}"));
    }

    @Test
    @DisplayName("an unknown id is 404 even when the team is also too big")
    void unknownIdBeforeRule() {
        expectProblem(404, post("/api/teams", team(UNKNOWN_WORKSHOP, "a", "b", "c", "d")));
    }

    // ---------------------------------------------------------------- errors of Spring MVC

    @ParameterizedTest
    @CsvSource({
            "GET,    /api/nothing,               404",
            "GET,    /api/workshops/abc,         400",
            "GET,    /api/students/not%20an%20id, 404",
            "GET,    /api/students?free=maybe,   400",
            "DELETE, /api/students/s1,           405",
            "PUT,    /api/teams,                 405",
            "POST,   /api/students/import,       415"})
    @DisplayName("requests that no controller accepts are problem+json too")
    void springErrors(String method, String path, int status) {
        URI address = URI.create(http.getRootUri() + path);
        expectProblem(status, http.exchange(
                RequestEntity.method(HttpMethod.valueOf(method), address).build(), JsonNode.class));
    }

    @Test
    @DisplayName("a body that is not JSON is 415")
    void wrongContentType() {
        expectProblem(415, send(HttpMethod.POST, "/api/workshops", "name=W", MediaType.TEXT_PLAIN));
    }

    // ---------------------------------------------------------------- answers

    @Test
    @DisplayName("Location is an address that answers with the new object")
    void location() {
        ResponseEntity<JsonNode> created = post("/api/workshops", workshop("W", null));

        JsonNode found = http.getForObject(created.getHeaders().getLocation(), JsonNode.class);
        assertEquals(created.getBody(), found);
        assertTrue(found.has("description") && found.get("description").isNull());
        assertTrue(found.has("instructorId") && found.get("instructorId").isNull());
    }

    @Test
    @DisplayName("free=true and free=false split the students")
    void freeFilter() {
        int workshopId = workshopWithInstructor();
        String member = newStudent();
        String free = newStudent();
        assertEquals(201, post("/api/teams", team(workshopId, member)).getStatusCode().value());

        Set<String> freeIds = idsOf("/api/students?free=true");
        Set<String> teamIds = idsOf("/api/students?free=false");
        assertTrue(freeIds.contains(free) && !freeIds.contains(member));
        assertTrue(teamIds.contains(member) && !teamIds.contains(free));
        Set<String> all = new TreeSet<>(freeIds);
        all.addAll(teamIds);
        assertEquals(idsOf("/api/students"), all);
    }

    // ---------------------------------------------------------------- CSV import

    @Test
    @DisplayName("an import answers 200 with the new students in file order")
    void importStudents() {
        String first = newId();
        String second = newId();

        ResponseEntity<JsonNode> answer = upload("file",
                "id,name,email\n" + first + ",\"Katz, Zo\u00EB\",z@univ.edu\n" + second + ",Bob,b@univ.edu\n",
                StandardCharsets.UTF_8);

        assertEquals(200, answer.getStatusCode().value());
        assertTrue(answer.getBody().isArray());
        assertEquals(2, answer.getBody().size());
        assertEquals("Katz, Zo\u00EB", answer.getBody().get(0).path("name").asText());
        assertEquals(get("/api/students/" + first).getBody(), answer.getBody().get(0));
        assertEquals(get("/api/students/" + second).getBody(), answer.getBody().get(1));
    }

    @Test
    @DisplayName("an import stops at the first rejected line with its status; the lines before it stay")
    void importStopsAtRejectedLine() {
        String taken = newStudent();
        String before = newId();
        String after = newId();
        JsonNode problem = expectProblem(409, upload("file", "id,name,email\n" + before + ",A,a@univ.edu\n"
                + taken + ",B,b@univ.edu\n" + after + ",C,c@univ.edu\n", StandardCharsets.UTF_8));
        assertTrue(problem.path("detail").asText().startsWith("Line 3: "));
        assertEquals(200, get("/api/students/" + before).getStatusCode().value());
        expectProblem(404, get("/api/students/" + after));

        expectProblem(400, upload("file", "id,name,email\n" + after + ",C,nobody\n", StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("an upload that is not the CSV file that was expected is 400, and too large a file is 413")
    void wrongUpload() {
        String line = newId() + ",Zo\u00EB,z@univ.edu\n";
        expectProblem(400, upload("file", "name,id,email\n" + line, StandardCharsets.UTF_8));
        expectProblem(400, upload("file", "", StandardCharsets.UTF_8));
        expectProblem(400, upload("file", "id,name,email\n" + line, StandardCharsets.ISO_8859_1));
        expectProblem(400, upload("other", "id,name,email\n" + line, StandardCharsets.UTF_8));
        expectProblem(400, send(HttpMethod.POST, "/api/students/import", "no parts here",
                MediaType.parseMediaType("multipart/form-data; boundary=x")));
        expectProblem(400, send(HttpMethod.POST, "/api/students/import", "no boundary",
                MediaType.MULTIPART_FORM_DATA));
        expectProblem(415, post("/api/students/import", "{}"));
        expectProblem(413, upload("file", "x".repeat(1024 * 1024 + 1), StandardCharsets.UTF_8));
    }

    // ---------------------------------------------------------------- threads

    @Test
    @DisplayName("parallel requests cannot take an instructor over the limit")
    void parallelTeams() throws Exception {
        int workshopId = workshopWithInstructor();
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String student = newStudent();
            requests.add(() -> post("/api/teams", team(workshopId, student)).getStatusCode().value());
        }

        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService threads = Executors.newFixedThreadPool(10)) {
            for (Future<Integer> answer : threads.invokeAll(requests)) {
                statuses.add(answer.get());
            }
        }

        assertEquals(5, statuses.stream().filter(status -> status == 201).count(), statuses.toString());
        assertEquals(15, statuses.stream().filter(status -> status == 422).count(), statuses.toString());
        assertEquals(5, idsOf("/api/workshops/" + workshopId + "/students").size());
    }

    // ---------------------------------------------------------------- helpers

    private static String newId() {
        return "t" + UUID.randomUUID().toString().substring(0, 13);
    }

    private String newStudent() {
        String id = newId();
        assertEquals(201, post("/api/students", person(id, "s@univ.edu")).getStatusCode().value());
        return id;
    }

    private int workshopWithInstructor() {
        String instructorId = newId();
        assertEquals(201, post("/api/instructors", person(instructorId, "i@univ.edu")).getStatusCode().value());
        int workshopId = post("/api/workshops", workshop("W", null)).getBody().path("id").asInt();
        assertEquals(200, put("/api/workshops/" + workshopId + "/instructor",
                "{\"instructorId\": \"" + instructorId + "\"}").getStatusCode().value());
        return workshopId;
    }

    private static String person(String id, String email) {
        return "{\"id\": \"%s\", \"name\": \"Somebody\", \"email\": \"%s\"}".formatted(id, email);
    }

    private static String workshop(String name, String description) {
        return "{\"name\": \"%s\", \"description\": %s}".formatted(name,
                description == null ? "null" : "\"" + description + "\"");
    }

    private static String team(int workshopId, String... studentIds) {
        return "{\"name\": \"T\", \"workshopId\": %d, \"studentIds\": [\"%s\"]}"
                .formatted(workshopId, String.join("\", \"", studentIds));
    }

    private Set<String> idsOf(String list) {
        Set<String> ids = new TreeSet<>();
        for (JsonNode element : get(list).getBody().path("content")) {
            ids.add(element.path("id").asText());
        }
        return ids;
    }

    private static Set<String> fieldsOf(JsonNode problem) {
        Set<String> fields = new TreeSet<>();
        for (JsonNode error : problem.path("errors")) {
            fields.add(error.path("field").asText());
        }
        return fields;
    }

    /** Checks the status, the content type and the three required fields of the problem. */
    private static JsonNode expectProblem(int status, ResponseEntity<JsonNode> answer) {
        assertEquals(status, answer.getStatusCode().value(), String.valueOf(answer.getBody()));
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, answer.getHeaders().getContentType());
        JsonNode problem = answer.getBody();
        assertEquals(status, problem.path("status").asInt());
        assertFalse(problem.path("title").asText().isBlank());
        assertFalse(problem.path("detail").asText().isBlank());
        return problem;
    }

    private ResponseEntity<JsonNode> get(String path) {
        return http.getForEntity(path, JsonNode.class);
    }

    private ResponseEntity<JsonNode> post(String path, String json) {
        return send(HttpMethod.POST, path, json, MediaType.APPLICATION_JSON);
    }

    private ResponseEntity<JsonNode> put(String path, String json) {
        return send(HttpMethod.PUT, path, json, MediaType.APPLICATION_JSON);
    }

    private ResponseEntity<JsonNode> upload(String part, String content, Charset charset) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        // A part is sent as a file only when it has a file name.
        parts.add(part, new ByteArrayResource(content.getBytes(charset)) {
            @Override
            public String getFilename() {
                return "students.csv";
            }
        });
        return http.exchange(RequestEntity.post("/api/students/import")
                .contentType(MediaType.MULTIPART_FORM_DATA).body(parts), JsonNode.class);
    }

    private ResponseEntity<JsonNode> send(HttpMethod method, String path, String body, MediaType type) {
        return http.exchange(RequestEntity.method(method, path).contentType(type).body(body), JsonNode.class);
    }
}
