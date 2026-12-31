package patmal.workshops.student.impl.app.controller;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.InstructorAssociation;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.StudentResponse;
import patmal.workshops.student.impl.app.dto.WorkshopCreate;
import patmal.workshops.student.impl.app.dto.WorkshopResponse;
import patmal.workshops.student.impl.exception.NotFoundException;

/** {@code /api/workshops}. */
@RestController
@RequestMapping("/api/workshops")
public class WorkshopController {

    private final WorkshopSystem system;
    private final DtoMapper mapper;

    @Autowired
    public WorkshopController(WorkshopSystem system, DtoMapper mapper) {
        this.system = system;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<WorkshopResponse> create(@Valid @RequestBody WorkshopCreate request) {
        synchronized (system) {
            Workshop workshop = system.createWorkshop(request.name(), request.description());
            return ResponseEntity.created(Locations.ofNew(workshop.getId())).body(mapper.toResponse(workshop));
        }
    }

    @GetMapping
    public PageResponse<WorkshopResponse> list() {
        synchronized (system) {
            return PageResponse.of(system.getWorkshops().stream().map(mapper::toResponse).toList());
        }
    }

    @GetMapping("/{id}")
    public WorkshopResponse get(@PathVariable Integer id) {
        synchronized (system) {
            return mapper.toResponse(find(id));
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        system.deleteWorkshop(id);
    }

    @PutMapping("/{id}/instructor")
    public WorkshopResponse setInstructor(@PathVariable Integer id, @Valid @RequestBody InstructorAssociation request) {
        synchronized (system) {
            Workshop workshop = find(id);
            Instructor instructor = system.getInstructor(request.instructorId());
            if (instructor == null) {
                throw new NotFoundException("Instructor '" + request.instructorId() + "' does not exist");
            }
            system.associateWorkshopWithInstructor(instructor, workshop);
            return mapper.toResponse(workshop);
        }
    }

    @GetMapping("/{id}/students")
    public PageResponse<StudentResponse> students(@PathVariable Integer id) {
        synchronized (system) {
            return mapper.toStudentPage(system.getStudentsOfWorkshop(find(id).getId()));
        }
    }

    @GetMapping("/{id}/interested-students")
    public PageResponse<StudentResponse> interestedStudents(@PathVariable Integer id) {
        synchronized (system) {
            return mapper.toStudentPage(system.getStudentsInterestedInWorkshop(find(id).getId()));
        }
    }

    private Workshop find(Integer id) {
        Workshop workshop = system.getWorkshop(id);
        if (workshop == null) {
            throw new NotFoundException("Workshop " + id + " does not exist");
        }
        return workshop;
    }
}
