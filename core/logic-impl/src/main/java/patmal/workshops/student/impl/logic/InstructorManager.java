package patmal.workshops.student.impl.logic;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.student.impl.exception.ConflictException;
import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.repository.WorkshopRepository;

/** The rules for instructors: creating them and checking that one belongs to this system. */
@Component
class InstructorManager {

    private static final Logger LOG = LogManager.getLogger(InstructorManager.class);

    private final WorkshopRepository repository;

    @Autowired
    InstructorManager(WorkshopRepository repository) {
        this.repository = repository;
    }

    Instructor create(String id, String name, String email) {
        try {
            Validation.requireValidPerson(id, name, email, "Instructor");
            if (repository.findInstructor(id) != null) {
                throw new ConflictException("An instructor with id '" + id + "' already exists");
            }
            InstructorImpl instructor = new InstructorImpl(id, name, email);
            repository.saveInstructor(instructor);
            LOG.info("Created instructor '{}' ({})", id, name);
            return instructor;
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected createInstructor: {}", e.getMessage());
            throw e;
        }
    }

    List<Instructor> getAll() {
        return new ArrayList<>(repository.findAllInstructors());
    }

    /** Returns null for an unknown id. */
    Instructor get(String id) {
        return repository.findInstructor(id);
    }

    /** Makes sure the given instructor was created by this system and returns our own object. */
    InstructorImpl resolve(Instructor instructor) {
        Validation.requireNonNull(instructor, "Instructor");
        InstructorImpl known = repository.findInstructor(instructor.getId());
        if (known == null || known != instructor) {
            throw new NotFoundException("Instructor '" + instructor.getId() + "' is not known to this system");
        }
        return known;
    }
}
