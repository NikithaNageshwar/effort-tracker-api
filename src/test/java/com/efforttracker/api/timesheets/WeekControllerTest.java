package com.efforttracker.api.timesheets;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.projects.Project;
import com.efforttracker.api.projects.Task;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import com.efforttracker.api.teams.Team;
import com.efforttracker.api.timesheets.dto.SendBackRequest;
import com.efforttracker.api.timesheets.dto.TeamWeekStatusResponse;
import com.efforttracker.api.timesheets.dto.TimeEntryRequest;
import com.efforttracker.api.timesheets.dto.WeekViewResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;

class WeekControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    private final LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

    @Test
    void memberCanSubmitAndWeekShowsAsSubmitted() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        HttpHeaders headers = authHeaders(member);

        ResponseEntity<Void> submitResponse = restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST, new HttpEntity<>(headers), Void.class);
        assertThat(submitResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        WeekViewResponse view = restTemplate.exchange(
                "/api/time-entries/week?weekStart=" + monday, HttpMethod.GET,
                new HttpEntity<>(headers), WeekViewResponse.class).getBody();
        assertThat(view.state()).isEqualTo(WeekState.SUBMITTED);
    }

    @Test
    void cannotAddAnEntryToASubmittedWeek() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders headers = authHeaders(member);

        restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST, new HttpEntity<>(headers), Void.class);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(new TimeEntryRequest(
                        monday, project.getId(), task.getId(), new BigDecimal("2.00"), "Late add", WorkState.FINISHED),
                        headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void managerCanAgreeASubmittedWeek() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(member, team);

        restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST, new HttpEntity<>(authHeaders(member)), Void.class);

        ResponseEntity<Void> agreeResponse = restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + monday + "/agree", HttpMethod.POST,
                new HttpEntity<>(authHeaders(manager)), Void.class);
        assertThat(agreeResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        WeekViewResponse view = restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + monday, HttpMethod.GET,
                new HttpEntity<>(authHeaders(manager)), WeekViewResponse.class).getBody();
        assertThat(view.state()).isEqualTo(WeekState.AGREED);
    }

    @Test
    void managerCanSendBackWithACommentAndMemberCanThenEditAgain() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(member, team);
        HttpHeaders memberHeaders = authHeaders(member);

        restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST, new HttpEntity<>(memberHeaders), Void.class);

        ResponseEntity<Void> sendBackResponse = restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + monday + "/send-back", HttpMethod.POST,
                new HttpEntity<>(new SendBackRequest("Please add descriptions"), authHeaders(manager)), Void.class);
        assertThat(sendBackResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        WeekViewResponse view = restTemplate.exchange(
                "/api/time-entries/week?weekStart=" + monday, HttpMethod.GET,
                new HttpEntity<>(memberHeaders), WeekViewResponse.class).getBody();
        assertThat(view.state()).isEqualTo(WeekState.SENT_BACK);
        assertThat(view.comment()).isEqualTo("Please add descriptions");

        // Corrected and resubmittable - the whole point of being sent back.
        ResponseEntity<String> createResponse = restTemplate.exchange(
                "/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(new TimeEntryRequest(
                        monday, project.getId(), task.getId(), new BigDecimal("3.00"), "Now with a description",
                        WorkState.FINISHED),
                        memberHeaders),
                String.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void sendBackRequiresANonBlankComment() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(member, team);
        restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST, new HttpEntity<>(authHeaders(member)), Void.class);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + monday + "/send-back", HttpMethod.POST,
                new HttpEntity<>(new SendBackRequest(""), authHeaders(manager)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void managerOfADifferentTeamCannotActOnThisMembersWeek() {
        Person realManager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person otherManager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(realManager);
        testDataFactory.addToTeam(member, team);
        testDataFactory.createTeam(otherManager);

        restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST, new HttpEntity<>(authHeaders(member)), Void.class);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + monday + "/agree", HttpMethod.POST,
                new HttpEntity<>(authHeaders(otherManager)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void cannotAgreeAWeekThatWasNeverSubmitted() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(member, team);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + monday + "/agree", HttpMethod.POST,
                new HttpEntity<>(authHeaders(manager)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void teamStatusShowsWhoHasAndHasNotSubmitted() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person submitted = testDataFactory.createPerson(PersonRole.MEMBER);
        Person notSubmitted = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(submitted, team);
        testDataFactory.addToTeam(notSubmitted, team);

        restTemplate.exchange(
                "/api/weeks/" + monday + "/submit", HttpMethod.POST,
                new HttpEntity<>(authHeaders(submitted)), Void.class);

        ResponseEntity<TeamWeekStatusResponse[]> response = restTemplate.exchange(
                "/api/teams/" + team.getId() + "/weeks?weekStart=" + monday, HttpMethod.GET,
                new HttpEntity<>(authHeaders(manager)), TeamWeekStatusResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody())
                .filteredOn(s -> s.personId().equals(submitted.getId()))
                .allMatch(s -> s.state() == WeekState.SUBMITTED);
        assertThat(response.getBody())
                .filteredOn(s -> s.personId().equals(notSubmitted.getId()))
                .allMatch(s -> s.state() == WeekState.OPEN);
    }
}
