package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import patmal.workshops.student.impl.exception.NotFoundException;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;
import patmal.workshops.student.impl.repository.WorkshopRepository;

/**
 * The rules for deleting, with everything that depends on the deleted object. Deleting a workshop
 * touches teams, students and the instructor, so it does not belong to the manager of one of them
 * (and {@link TeamManager} already uses {@link WorkshopManager}, which therefore cannot use it back).
 *
 * <p>Students and instructors are never deleted.
 */
@Component
class DeleteManager {

    private static final Logger LOG = LogManager.getLogger(DeleteManager.class);

    private final WorkshopRepository repository;

    @Autowired
    DeleteManager(WorkshopRepository repository) {
        this.repository = repository;
    }

    /** The students of the team become free. */
    void deleteTeam(Integer id) {
        try {
            Validation.requireNonNull(id, "Team id");
            TeamImpl team = repository.findTeam(id);
            if (team == null) {
                throw new NotFoundException("Team " + id + " does not exist");
            }
            delete(team);
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected deleteTeam: {}", e.getMessage());
            throw e;
        }
    }

    /** Deletes the teams of the workshop too, and removes it from its instructor and from all preferences. */
    void deleteWorkshop(Integer id) {
        try {
            Validation.requireNonNull(id, "Workshop id");
            WorkshopImpl workshop = repository.findWorkshop(id);
            if (workshop == null) {
                throw new NotFoundException("Workshop " + id + " does not exist");
            }
            for (TeamImpl team : repository.findAllTeams()) {
                if (id.equals(team.getWorkshop().getId())) {
                    delete(team);
                }
            }
            for (StudentImpl student : repository.findAllStudents()) {
                student.removePreferredWorkshop(id);
            }
            workshop.setInstructor(null);
            repository.deleteWorkshop(id);
            LOG.info("Deleted workshop {} '{}'", id, workshop.getName());
        } catch (IllegalArgumentException e) {
            LOG.warn("Rejected deleteWorkshop: {}", e.getMessage());
            throw e;
        }
    }

    private void delete(TeamImpl team) {
        int freed = team.getStudents().size();
        team.releaseStudents();
        repository.deleteTeam(team.getId());
        LOG.info("Deleted team {} '{}', students that are free again: {}", team.getId(), team.getName(), freed);
    }
}
