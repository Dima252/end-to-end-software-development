package patmal.workshops.student.impl.logic;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.exception.ConflictException;
import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.repository.WorkshopRepository;

/** The rules for students: creating them, finding the free ones, and their workshop preferences. */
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
            Validation.requireValidPerson(id, name, email, "Student");
            if (repository.findStudent(id) != null) {
                throw new ConflictException("A student with id '" + id + "' already exists");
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

    /**
     * Replaces the preferences of a student. They are not enforced, so the team of the student does
     * not matter. If one workshop does not exist, nothing changes.
     */
    Student updatePreferences(String studentId, List<Integer> workshopIds) {
        try {
            Validation.requireNonNull(studentId, "Student id");
            Validation.requireDistinct(workshopIds, "Preferred workshops");
            StudentImpl student = repository.findStudent(studentId);
            if (student == null) {
                throw new NotFoundException("Student '" + studentId + "' does not exist");
            }
            for (Integer workshopId : workshopIds) {
                if (repository.findWorkshop(workshopId) == null) {
                    throw new NotFoundException("Workshop " + workshopId + " does not exist");
                }
            }
            student.setPreferredWorkshopIds(workshopIds);
            LOG.info("Student '{}' now prefers workshops {}", studentId, workshopIds);
            return student;
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected updateStudentPreferences: {}", e.getMessage());
            throw e;
        }
    }

    /** Returns an empty list for an unknown workshop id. */
    List<Student> getInterestedIn(Integer workshopId) {
        List<Student> interested = new ArrayList<>();
        for (StudentImpl student : repository.findAllStudents()) {
            if (student.prefers(workshopId)) {
                interested.add(student);
            }
        }
        return interested;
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
