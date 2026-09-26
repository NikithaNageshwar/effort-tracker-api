package com.efforttracker.api.teams;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import com.efforttracker.api.teams.dto.AddMemberRequest;
import com.efforttracker.api.teams.dto.TeamCreateRequest;
import com.efforttracker.api.teams.dto.TeamResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class TeamControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    @Test
    void adminCanCreateATeamAndAddAMember() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<TeamResponse> createResponse = restTemplate.exchange(
                "/api/teams", HttpMethod.POST,
                new HttpEntity<>(new TeamCreateRequest("Platform Team", manager.getId()), authHeaders(admin)),
                TeamResponse.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long teamId = createResponse.getBody().id();

        ResponseEntity<TeamResponse> addMemberResponse = restTemplate.exchange(
                "/api/teams/" + teamId + "/members", HttpMethod.POST,
                new HttpEntity<>(new AddMemberRequest(member.getId()), authHeaders(admin)),
                TeamResponse.class);

        assertThat(addMemberResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(addMemberResponse.getBody().members()).hasSize(1);
        assertThat(addMemberResponse.getBody().members().get(0).personId()).isEqualTo(member.getId());
    }

    @Test
    void anyAuthenticatedPersonCanFetchOneTeamById() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);

        ResponseEntity<TeamResponse> response = restTemplate.exchange(
                "/api/teams/" + team.getId(), HttpMethod.GET, new HttpEntity<>(authHeaders(member)), TeamResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().id()).isEqualTo(team.getId());
    }

    @Test
    void nonAdminCannotCreateATeam() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/teams", HttpMethod.POST,
                new HttpEntity<>(new TeamCreateRequest("Should Not Work", manager.getId()), authHeaders(member)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void personAlreadyOnAnotherTeamCannotBeAddedToASecondTeam() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Team firstTeam = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(member, firstTeam);

        ResponseEntity<TeamResponse> secondTeamResponse = restTemplate.exchange(
                "/api/teams", HttpMethod.POST,
                new HttpEntity<>(new TeamCreateRequest("Second Team", manager.getId()), authHeaders(admin)),
                TeamResponse.class);
        Long secondTeamId = secondTeamResponse.getBody().id();

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/teams/" + secondTeamId + "/members", HttpMethod.POST,
                new HttpEntity<>(new AddMemberRequest(member.getId()), authHeaders(admin)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
