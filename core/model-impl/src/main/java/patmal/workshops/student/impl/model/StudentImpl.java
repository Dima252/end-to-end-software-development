package patmal.workshops.student.impl.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;

/**
 * A student only keeps a reference to its team. Team name, instructor and team mates are
 * all derived from that team, so they can never get out of sync.
 *
 * <p>The preferences are stored here only, as workshop ids. The students interested in a workshop
 * are found through them.
 */
public class StudentImpl extends PersonImpl implements Student {

    private final Set<Integer> preferredWorkshopIds = new LinkedHashSet<>();
    private TeamImpl team;

    public StudentImpl(String id, String name, String email) {
        super(id, name, email);
    }

    /** The student's team, or null for a free student. */
    public TeamImpl getTeam() {
        return team;
    }

    public boolean isFree() {
        return team == null;
    }

    /** Only one side of the relation. Use {@link TeamImpl#addStudent} to keep both sides in sync. */
    void setTeam(TeamImpl team) {
        this.team = team;
    }

    @Override
    public String getTeamName() {
        return team == null ? null : team.getName();
    }

    @Override
    public Instructor getInstructor() {
        return team == null ? null : team.getWorkshop().getInstructor();
    }

    @Override
    public List<Student> getTeamMates() {
        List<Student> mates = new ArrayList<>();
        if (team != null) {
            for (StudentImpl member : team.members()) {
                if (!member.equals(this)) {
                    mates.add(member);
                }
            }
        }
        return mates;
    }

    /** Returns a copy, so callers cannot change the internal state. */
    @Override
    public List<Integer> getPreferredWorkshopIds() {
        return new ArrayList<>(preferredWorkshopIds);
    }

    public boolean prefers(Integer workshopId) {
        return preferredWorkshopIds.contains(workshopId);
    }

    /** Replaces all the preferences. The caller must make sure that the workshops exist. */
    public void setPreferredWorkshopIds(Collection<Integer> workshopIds) {
        preferredWorkshopIds.clear();
        preferredWorkshopIds.addAll(workshopIds);
    }

    /** Does nothing when the workshop is not among the preferences. */
    public void removePreferredWorkshop(Integer workshopId) {
        preferredWorkshopIds.remove(workshopId);
    }
}
