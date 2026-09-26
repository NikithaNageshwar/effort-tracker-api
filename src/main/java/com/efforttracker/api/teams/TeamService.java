package com.efforttracker.api.teams;

import com.efforttracker.api.common.exception.ConflictException;
import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.common.exception.ValidationException;
import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRepository;
import com.efforttracker.api.people.PersonService;
import com.efforttracker.api.teams.dto.AddMemberRequest;
import com.efforttracker.api.teams.dto.TeamCreateRequest;
import com.efforttracker.api.teams.dto.TeamResponse;
import com.efforttracker.api.teams.dto.TeamUpdateRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teamRepository;
    private final PersonRepository personRepository;
    private final PersonService personService;

    public TeamService(TeamRepository teamRepository, PersonRepository personRepository, PersonService personService) {
        this.teamRepository = teamRepository;
        this.personRepository = personRepository;
        this.personService = personService;
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> list() {
        return teamRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TeamResponse getById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public TeamResponse create(TeamCreateRequest request) {
        if (teamRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("A team named '" + request.name() + "' already exists");
        }
        Team team = new Team();
        team.setName(request.name());
        team.setManager(personService.getOrThrow(request.managerPersonId()));
        return toResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse update(Long id, TeamUpdateRequest request) {
        Team team = getOrThrow(id);

        if (!team.getName().equalsIgnoreCase(request.name()) && teamRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("A team named '" + request.name() + "' already exists");
        }

        team.setName(request.name());
        team.setManager(personService.getOrThrow(request.managerPersonId()));
        return toResponse(team);
    }

    @Transactional
    public TeamResponse addMember(Long teamId, AddMemberRequest request) {
        Team team = getOrThrow(teamId);
        Person person = personService.getOrThrow(request.personId());

        if (person.getTeam() != null && !person.getTeam().getId().equals(teamId)) {
            throw new ConflictException(
                    "'" + person.getFullName() + "' is already on team '" + person.getTeam().getName() + "'");
        }

        person.setTeam(team);
        return toResponse(team);
    }

    @Transactional
    public TeamResponse removeMember(Long teamId, Long personId) {
        Team team = getOrThrow(teamId);
        Person person = personService.getOrThrow(personId);

        if (person.getTeam() == null || !person.getTeam().getId().equals(teamId)) {
            throw new ValidationException("'" + person.getFullName() + "' is not on this team");
        }

        person.setTeam(null);
        return toResponse(team);
    }

    // Used by WeekService to check "is this manager allowed to act on this
    // person's week" - public because that service lives in a different
    // domain package.
    @Transactional(readOnly = true)
    public Team getOrThrow(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Team " + id + " not found"));
    }

    private TeamResponse toResponse(Team team) {
        List<TeamResponse.MemberSummary> members = personRepository.findByTeamId(team.getId()).stream()
                .map(p -> new TeamResponse.MemberSummary(p.getId(), p.getFullName()))
                .toList();
        return new TeamResponse(
                team.getId(), team.getName(), team.getManager().getId(), team.getManager().getFullName(), members);
    }
}
