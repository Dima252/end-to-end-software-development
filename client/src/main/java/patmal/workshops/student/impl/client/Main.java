package patmal.workshops.student.impl.client;

import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Walks through the workshop system over HTTP, and prints what it sends and what it gets.
 *
 * <p>The one optional argument is the address of the server. The exit code is 0 when every step got
 * the answer it expected, and 1 otherwise.
 */
public class Main {

    private static final String DEFAULT_ADDRESS = "http://localhost:8080";

    private final ApiClient api;

    // The server keeps its data between runs, so every run needs person ids of its own
    private final String run = Long.toString(System.currentTimeMillis(), 36);
    private final String instructorId = "i-" + run;
    private final String aliceId = "alice-" + run;
    private final String bobId = "bob-" + run;
    private final String carolId = "carol-" + run;

    private Main(ApiClient api) {
        this.api = api;
    }

    public static void main(String[] args) throws InterruptedException {
        String address = args.length > 0 ? args[0] : DEFAULT_ADDRESS;
        try (ApiClient api = new ApiClient(address)) {
            new Main(api).runScenario();
            System.out.println("Done: every step got the expected answer.");
            return;
        } catch (ConnectException | HttpConnectTimeoutException e) {
            System.err.println("No server answers at " + address + ". Is it running?");
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.err.println("The scenario stopped: " + e.getMessage());
        }
        System.exit(1);
    }

    private void runScenario() throws IOException, InterruptedException {
        title("1. Create an instructor, two workshops and three students");
        createPerson("/api/instructors", instructorId, "Dana Levi", "dana.levi@univ.edu");
        int javaId = createWorkshop("Java Workshop", "Object oriented programming with Java");
        int springId = createWorkshop("Spring Workshop", "Servers with Spring Boot");
        createPerson("/api/students", aliceId, "Alice Cohen", "alice@students.edu");
        createPerson("/api/students", bobId, "Bob Mizrahi", "bob@students.edu");
        createPerson("/api/students", carolId, "Carol Peretz", "carol@students.edu");

        title("2. Make the instructor the teacher of both workshops");
        setInstructor(javaId);
        setInstructor(springId);

        title("3. Create a team of two students in the first workshop");
        int teamId = api.post("/api/teams", team("Alpha", javaId, aliceId, bobId)).required("id").intValue();

        title("4. Set the preferences of the third student, and list who is interested in a workshop");
        ObjectNode preferences = api.newBody();
        preferences.putArray("workshopIds").add(javaId).add(springId);
        api.put("/api/students/" + carolId + "/preferences", preferences);
        api.get("/api/workshops/" + springId + "/interested-students");

        title("5. Read the team, a student, and the free students");
        api.get("/api/teams/" + teamId);
        api.get("/api/students/" + aliceId);
        api.get("/api/students?free=true");

        title("6. Provoke an error: a second team with a student that is already in a team");
        JsonNode problem = api.send("POST", "/api/teams", team("Beta", springId, aliceId, carolId), 409);
        System.out.println("status: " + problem.required("status").asText());
        System.out.println("detail: " + problem.required("detail").asText());
        System.out.println();

        title("7. Delete the team: its students are free again");
        api.delete("/api/teams/" + teamId);
        checkFree(aliceId);
        checkFree(bobId);
        api.get("/api/students?free=true");
    }

    private void createPerson(String path, String id, String name, String email)
            throws IOException, InterruptedException {
        api.post(path, api.newBody().put("id", id).put("name", name).put("email", email));
    }

    /** Returns the id that the server gave to the new workshop. */
    private int createWorkshop(String name, String description) throws IOException, InterruptedException {
        ObjectNode workshop = api.newBody().put("name", name).put("description", description);
        return api.post("/api/workshops", workshop).required("id").intValue();
    }

    private void setInstructor(int workshopId) throws IOException, InterruptedException {
        api.put("/api/workshops/" + workshopId + "/instructor", api.newBody().put("instructorId", instructorId));
    }

    private ObjectNode team(String name, int workshopId, String... studentIds) {
        ObjectNode team = api.newBody().put("name", name).put("workshopId", workshopId);
        ArrayNode ids = team.putArray("studentIds");
        for (String studentId : studentIds) {
            ids.add(studentId);
        }
        return team;
    }

    private void checkFree(String studentId) throws IOException, InterruptedException {
        JsonNode student = api.get("/api/students/" + studentId);
        if (!student.required("teamId").isNull()) {
            throw new IllegalStateException("Student " + studentId + " is still in a team");
        }
        System.out.println("Student " + studentId + " is free.");
        System.out.println();
    }

    private static void title(String text) {
        System.out.println("=== " + text + " ===");
        System.out.println();
    }
}
