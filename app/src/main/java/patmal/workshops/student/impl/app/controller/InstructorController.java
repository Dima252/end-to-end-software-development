package patmal.workshops.student.impl.app.controller;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.InstructorCreate;
import patmal.workshops.student.impl.app.dto.InstructorResponse;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.StudentResponse;
import patmal.workshops.student.impl.exception.NotFoundException;

/**
 * {@code /api/instructors}.
 *
 * <p>Like in all the controllers, the call and the mapping of its result happen under the lock of the
 * system, because the returned model objects are live and other requests may change them.
 */
@RestController
@RequestMapping("/api/instructors")
public class InstructorController {

    private final WorkshopSystem system;
    private final DtoMapper mapper;

    @Autowired
    public InstructorController(WorkshopSystem system, DtoMapper mapper) {
        this.system = system;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<InstructorResponse> create(@Valid @RequestBody InstructorCreate request) {
        synchronized (system) {
            Instructor instructor = system.createInstructor(request.id(), request.name(), request.email());
            return ResponseEntity.created(Locations.ofNew(instructor.getId())).body(mapper.toResponse(instructor));
        }
    }

    @GetMapping
    public PageResponse<InstructorResponse> list() {
        synchronized (system) {
            return PageResponse.of(system.getInstructors().stream().map(mapper::toResponse).toList());
        }
    }

    @GetMapping("/{id}")
    public InstructorResponse get(@PathVariable String id) {
        synchronized (system) {
            return mapper.toResponse(find(id));
        }
    }

    @GetMapping("/{id}/students")
    public PageResponse<StudentResponse> students(@PathVariable String id) {
        synchronized (system) {
            return mapper.toStudentPage(system.getStudentsOfInstructor(find(id).getId()));
        }
    }

    private Instructor find(String id) {
        Instructor instructor = system.getInstructor(id);
        if (instructor == null) {
            throw new NotFoundException("Instructor '" + id + "' does not exist");
        }
        return instructor;
    }
}
