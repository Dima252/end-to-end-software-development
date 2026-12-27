package patmal.workshops.student.impl.logic;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.exception.ConflictException;
import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;
import patmal.workshops.student.impl.repository.WorkshopRepository;

/** The rules for workshops: creating them, linking them to instructors, checking that one belongs to this system. */
@Component
class WorkshopManager {

    private static final Logger LOG = LogManager.getLogger(WorkshopManager.class);

    private final WorkshopRepository repository;
    private final InstructorManager instructors;

    @Autowired
    WorkshopManager(WorkshopRepository repository, InstructorManager instructors) {
        this.repository = repository;
        this.instructors = instructors;
    }

    Workshop create(String name, String description) {
        WorkshopImpl workshop = new WorkshopImpl(repository.nextWorkshopId(), name, description);
        repository.saveWorkshop(workshop);
        LOG.info("Created workshop {} '{}'", workshop.getId(), name);
        return workshop;
    }

    /** A workshop has one instructor, which cannot be replaced (not even by the same one). */
    void associate(Instructor instructor, Workshop workshop) {
        try {
            Validation.requireNonNull(instructor, "Instructor");
            Validation.requireNonNull(workshop, "Workshop");
            InstructorImpl knownInstructor = instructors.resolve(instructor);
            WorkshopImpl knownWorkshop = resolve(workshop);
            if (knownWorkshop.getInstructor() != null) {
                throw new ConflictException("Workshop " + knownWorkshop.getId() + " already has an instructor, '"
                        + knownWorkshop.getInstructor().getId() + "'");
            }
            knownWorkshop.setInstructor(knownInstructor);
            LOG.info("Assigned workshop {} to instructor '{}'", knownWorkshop.getId(), knownInstructor.getId());
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected associateWorkshopWithInstructor: {}", e.getMessage());
            throw e;
        }
    }

    List<Workshop> getAll() {
        return new ArrayList<>(repository.findAllWorkshops());
    }

    /** Returns null for an unknown id. */
    Workshop get(Integer id) {
        return repository.findWorkshop(id);
    }

    /** Makes sure the given workshop was created by this system and returns our own object. */
    WorkshopImpl resolve(Workshop workshop) {
        Validation.requireNonNull(workshop, "Workshop");
        WorkshopImpl known = repository.findWorkshop(workshop.getId());
        if (known == null || known != workshop) {
            throw new NotFoundException("Workshop '" + workshop.getId() + "' is not known to this system");
        }
        return known;
    }
}
