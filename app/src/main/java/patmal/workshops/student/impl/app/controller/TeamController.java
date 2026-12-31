package patmal.workshops.student.impl.app.controller;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.TeamCreate;
import patmal.workshops.student.impl.app.dto.TeamResponse;
import patmal.workshops.student.impl.exception.NotFoundException;

/** {@code /api/teams}. */
@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final WorkshopSystem system;
    private final DtoMapper mapper;

    @Autowired
    public TeamController(WorkshopSystem system, DtoMapper mapper) {
        this.system = system;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<TeamResponse> create(@Valid @RequestBody TeamCreate request) {
        synchronized (system) {
            Workshop workshop = system.getWorkshop(request.workshopId());
            if (workshop == null) {
                throw new NotFoundException("Workshop " + request.workshopId() + " does not exist");
            }
            Team team = system.createTeam(request.name(), workshop, request.studentIds());
            return ResponseEntity.created(Locations.ofNew(team.getId())).body(mapper.toResponse(team));
        }
    }

    @GetMapping
    public PageResponse<TeamResponse> list() {
        synchronized (system) {
            return PageResponse.of(system.getTeams().stream().map(mapper::toResponse).toList());
        }
    }

    @GetMapping("/{id}")
    public TeamResponse get(@PathVariable Integer id) {
        synchronized (system) {
            Team team = system.getTeam(id);
            if (team == null) {
                throw new NotFoundException("Team " + id + " does not exist");
            }
            return mapper.toResponse(team);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        system.deleteTeam(id);
    }
}
