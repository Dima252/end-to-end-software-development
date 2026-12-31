package patmal.workshops.student.impl.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Sends JSON requests to the server, and prints every request and its answer. */
class ApiClient implements AutoCloseable {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration ANSWER_TIMEOUT = Duration.ofSeconds(30);

    private final String serverAddress;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    private final ObjectMapper json = new ObjectMapper();

    /** @param serverAddress for example {@code http://localhost:8080} */
    ApiClient(String serverAddress) {
        this.serverAddress = serverAddress;
    }

    /** An empty JSON object, to be filled in and sent as the body of a request. */
    ObjectNode newBody() {
        return json.createObjectNode();
    }

    JsonNode get(String path) throws IOException, InterruptedException {
        return send("GET", path, null, 200);
    }

    JsonNode post(String path, JsonNode body) throws IOException, InterruptedException {
        return send("POST", path, body, 201);
    }

    JsonNode put(String path, JsonNode body) throws IOException, InterruptedException {
        return send("PUT", path, body, 200);
    }

    void delete(String path) throws IOException, InterruptedException {
        send("DELETE", path, null, 204);
    }

    /**
     * Sends one request and returns the body of the answer (an empty node when there is none).
     *
     * @param body           the JSON to send, or {@code null} for a request without a body
     * @param expectedStatus the status that this step of the scenario must get
     * @throws IllegalStateException if the server answers with another status
     */
    JsonNode send(String method, String path, JsonNode body, int expectedStatus)
            throws IOException, InterruptedException {
        System.out.println("> " + method + " " + path);
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(serverAddress + path))
                .timeout(ANSWER_TIMEOUT)
                .header("Accept", "application/json, application/problem+json");
        if (body == null) {
            request.method(method, BodyPublishers.noBody());
        } else {
            System.out.println(body.toPrettyString());
            request.header("Content-Type", "application/json")
                    .method(method, BodyPublishers.ofString(json.writeValueAsString(body)));
        }

        HttpResponse<String> response = http.send(request.build(), BodyHandlers.ofString());
        System.out.println("< " + response.statusCode());
        if (response.statusCode() != expectedStatus) {
            throw new IllegalStateException(method + " " + path + " was expected to answer " + expectedStatus
                    + " but answered " + response.statusCode() + ": " + response.body());
        }
        JsonNode answer = json.readTree(response.body());
        if (!answer.isMissingNode()) {
            System.out.println(answer.toPrettyString());
        }
        System.out.println();
        return answer;
    }

    @Override
    public void close() {
        http.close();
    }
}
