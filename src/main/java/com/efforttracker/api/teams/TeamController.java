package com.efforttracker.api.teams;

import com.efforttracker.api.teams.dto.AddMemberRequest;
import com.efforttracker.api.teams.dto.TeamCreateRequest;
import com.efforttracker.api.teams.dto.TeamResponse;
import com.efforttracker.api.teams.dto.TeamUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public List<TeamResponse> list() {
        return teamService.list();
    }

    @GetMapping("/{id}")
    public TeamResponse get(@PathVariable Long id) {
        return teamService.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse create(@Valid @RequestBody TeamCreateRequest request) {
        return teamService.create(request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TeamResponse update(@PathVariable Long id, @Valid @RequestBody TeamUpdateRequest request) {
        return teamService.update(id, request);
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("hasRole('ADMIN')")
    public TeamResponse addMember(@PathVariable Long id, @Valid @RequestBody AddMemberRequest request) {
        return teamService.addMember(id, request);
    }

    @DeleteMapping("/{id}/members/{personId}")
    @PreAuthorize("hasRole('ADMIN')")
    public TeamResponse removeMember(@PathVariable Long id, @PathVariable Long personId) {
        return teamService.removeMember(id, personId);
    }
}
