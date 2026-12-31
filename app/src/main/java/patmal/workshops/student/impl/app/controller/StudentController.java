package patmal.workshops.student.impl.app.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.PreferencesUpdate;
import patmal.workshops.student.impl.app.dto.StudentCreate;
import patmal.workshops.student.impl.app.dto.StudentResponse;
import patmal.workshops.student.impl.exception.NotFoundException;

/** {@code /api/students}. */
@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final WorkshopSystem system;
    private final DtoMapper mapper;

    @Autowired
    public StudentController(WorkshopSystem system, DtoMapper mapper) {
        this.system = system;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentCreate request) {
        synchronized (system) {
            Student student = system.createStudent(request.id(), request.name(), request.email());
            return ResponseEntity.created(Locations.ofNew(student.getId())).body(mapper.toResponse(student));
        }
    }

    /** All the students, only the free ones ({@code free=true}), or only those in a team ({@code free=false}). */
    @GetMapping
    public PageResponse<StudentResponse> list(@RequestParam(required = false) Boolean free) {
        synchronized (system) {
            List<Student> students = Boolean.TRUE.equals(free) ? system.getFreeStudents() : system.getStudents();
            if (Boolean.FALSE.equals(free)) {
                students.removeAll(system.getFreeStudents());
            }
            return mapper.toStudentPage(students);
        }
    }

    /**
     * The students of a CSV file. The Java API reads from a file, so each request uses a temporary file
     * of its own. The upload is copied before the lock is taken, so it does not hold up other requests.
     */
    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<StudentResponse> importStudents(@RequestParam("file") MultipartFile upload) throws IOException {
        Path file = Files.createTempFile("workshop-import-", ".csv");
        try {
            upload.transferTo(file);
            synchronized (system) {
                return system.importStudentDataFromFile(file.toFile()).stream().map(mapper::toResponse).toList();
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @GetMapping("/{id}")
    public StudentResponse get(@PathVariable String id) {
        synchronized (system) {
            Student student = system.getStudent(id);
            if (student == null) {
                throw new NotFoundException("Student '" + id + "' does not exist");
            }
            return mapper.toResponse(student);
        }
    }

    @PutMapping("/{id}/preferences")
    public StudentResponse setPreferences(@PathVariable String id, @Valid @RequestBody PreferencesUpdate request) {
        synchronized (system) {
            return mapper.toResponse(system.updateStudentPreferences(id, request.workshopIds()));
        }
    }
}
