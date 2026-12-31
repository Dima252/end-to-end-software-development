package patmal.workshops.student.impl.app.controller;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import patmal.workshops.api.logic.WorkshopSystem;

/**
 * {@code /api/export}: the three export documents of the Java API. The API writes to a file, so each
 * request uses a temporary file of its own and sends its content as it is.
 */
@RestController
@RequestMapping(path = "/api/export", produces = MediaType.APPLICATION_JSON_VALUE)
public class ExportController {

    private final WorkshopSystem system;

    @Autowired
    public ExportController(WorkshopSystem system) {
        this.system = system;
    }

    @GetMapping("/instructors")
    public byte[] instructors() throws IOException {
        return export(system::exportInstructorsDataToJson);
    }

    @GetMapping("/students")
    public byte[] students() throws IOException {
        return export(system::exportStudentsDataToJson);
    }

    @GetMapping("/teams")
    public byte[] teams() throws IOException {
        return export(system::exportTeamsDataToJson);
    }

    /** No lock here: the export itself is one synchronized call, and the file belongs to this request only. */
    private static byte[] export(Consumer<File> operation) throws IOException {
        Path file = Files.createTempFile("workshop-export-", ".json");
        try {
            operation.accept(file.toFile());
            return Files.readAllBytes(file);
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
