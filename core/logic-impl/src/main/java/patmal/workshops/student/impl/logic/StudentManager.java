package patmal.workshops.student.impl.logic;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.repository.WorkshopRepository;

/** The rules for students: creating them, and finding the free ones. */
@Component
class StudentManager {

    private static final Logger LOG = LogManager.getLogger(StudentManager.class);

    private final WorkshopRepository repository;

    @Autowired
    StudentManager(WorkshopRepository repository) {
        this.repository = repository;
    }

    Student create(String id, String name, String email) {
        try {
            Validation.requireNonNull(id, "Student id");
            Validation.requireValidEmail(email, "Student e-mail");
            if (repository.findStudent(id) != null) {
                throw new IllegalArgumentException("A student with id '" + id + "' already exists");
            }
            StudentImpl student = new StudentImpl(id, name, email);
            repository.saveStudent(student);
            LOG.info("Created student '{}' ({})", id, name);
            return student;
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected createStudent: {}", e.getMessage());
            throw e;
        }
    }

    List<Student> getAll() {
        return new ArrayList<>(repository.findAllStudents());
    }

    /** Returns null for an unknown id. */
    Student get(String id) {
        return repository.findStudent(id);
    }

    List<Student> getFree() {
        List<Student> free = new ArrayList<>();
        for (StudentImpl student : repository.findAllStudents()) {
            if (student.isFree()) {
                free.add(student);
            }
        }
        return free;
    }
}
