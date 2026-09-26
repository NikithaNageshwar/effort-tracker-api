package com.efforttracker.api.reports;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.projects.Project;
import com.efforttracker.api.projects.Task;
import com.efforttracker.api.reports.dto.ReportResponse;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import com.efforttracker.api.teams.Team;
import com.efforttracker.api.timesheets.WorkState;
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
import static org.assertj.core.api.Assertions.tuple;

class ReportControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    private final LocalDate thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    private final LocalDate lastWeekMonday = thisMonday.minusWeeks(1);
    private final LocalDate twoWeeksAgoMonday = thisMonday.minusWeeks(2);

    @Test
    void reportsCorrectTotalsBrokenDownByPersonProjectAndWeek() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project projectX = testDataFactory.createProjectNamed("Project X");
        Project projectY = testDataFactory.createProjectNamed("Project Y");
        Task taskX = testDataFactory.createTask(projectX);
        Task taskY = testDataFactory.createTask(projectY);
        HttpHeaders headers = authHeaders(member);

        createEntry(headers, twoWeeksAgoMonday, projectX, taskX, "3.00");
        createEntry(headers, twoWeeksAgoMonday, projectY, taskY, "2.00");
        createEntry(headers, lastWeekMonday, projectX, taskX, "4.00");

        ResponseEntity<ReportResponse> response = restTemplate.exchange(
                "/api/reports?from=" + twoWeeksAgoMonday + "&to=" + lastWeekMonday.plusDays(6),
                HttpMethod.GET, new HttpEntity<>(headers), ReportResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        ReportResponse body = response.getBody();
        assertThat(body.totalHours()).isEqualByComparingTo("9.00");

        assertThat(body.byProject())
                .extracting(ReportResponse.ProjectTotal::projectName, p -> p.totalHours().stripTrailingZeros())
                .containsExactlyInAnyOrder(
                        tuple("Project X", new BigDecimal("7").stripTrailingZeros()),
                        tuple("Project Y", new BigDecimal("2").stripTrailingZeros()));

        assertThat(body.byWeek())
                .extracting(ReportResponse.WeekTotal::weekStart, w -> w.totalHours().stripTrailingZeros())
                .containsExactlyInAnyOrder(
                        tuple(twoWeeksAgoMonday, new BigDecimal("5").stripTrailingZeros()),
                        tuple(lastWeekMonday, new BigDecimal("4").stripTrailingZeros()));

        assertThat(body.byPerson()).hasSize(1);
        assertThat(body.byPerson().get(0).totalHours()).isEqualByComparingTo("9.00");
    }

    @Test
    void projectFilterNarrowsTheTotal() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project projectX = testDataFactory.createProjectNamed("Project X");
        Project projectY = testDataFactory.createProjectNamed("Project Y");
        Task taskX = testDataFactory.createTask(projectX);
        Task taskY = testDataFactory.createTask(projectY);
        HttpHeaders headers = authHeaders(member);

        createEntry(headers, twoWeeksAgoMonday, projectX, taskX, "3.00");
        createEntry(headers, twoWeeksAgoMonday, projectY, taskY, "2.00");

        ResponseEntity<ReportResponse> response = restTemplate.exchange(
                "/api/reports?from=" + twoWeeksAgoMonday + "&to=" + twoWeeksAgoMonday.plusDays(6)
                        + "&projectId=" + projectX.getId(),
                HttpMethod.GET, new HttpEntity<>(headers), ReportResponse.class);

        assertThat(response.getBody().totalHours()).isEqualByComparingTo("3.00");
        assertThat(response.getBody().byProject()).hasSize(1);
    }

    @Test
    void weekStateFilterOnlyCountsAgreedWeeks() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(member, team);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders memberHeaders = authHeaders(member);

        createEntry(memberHeaders, twoWeeksAgoMonday, project, task, "5.00");
        createEntry(memberHeaders, lastWeekMonday, project, task, "4.00");

        restTemplate.exchange("/api/weeks/" + twoWeeksAgoMonday + "/submit", HttpMethod.POST,
                new HttpEntity<>(memberHeaders), Void.class);
        restTemplate.exchange(
                "/api/people/" + member.getId() + "/weeks/" + twoWeeksAgoMonday + "/agree", HttpMethod.POST,
                new HttpEntity<>(authHeaders(manager)), Void.class);
        // lastWeekMonday is left OPEN - never submitted.

        ResponseEntity<ReportResponse> response = restTemplate.exchange(
                "/api/reports?from=" + twoWeeksAgoMonday + "&to=" + lastWeekMonday.plusDays(6) + "&weekState=AGREED",
                HttpMethod.GET, new HttpEntity<>(memberHeaders), ReportResponse.class);

        assertThat(response.getBody().totalHours()).isEqualByComparingTo("5.00");
    }

    @Test
    void managerCanReportOnTheirWholeTeam() {
        Person manager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person memberA = testDataFactory.createPerson(PersonRole.MEMBER);
        Person memberB = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(manager);
        testDataFactory.addToTeam(memberA, team);
        testDataFactory.addToTeam(memberB, team);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);

        createEntry(authHeaders(memberA), twoWeeksAgoMonday, project, task, "3.00");
        createEntry(authHeaders(memberB), twoWeeksAgoMonday, project, task, "6.00");

        ResponseEntity<ReportResponse> response = restTemplate.exchange(
                "/api/reports?teamId=" + team.getId() + "&from=" + twoWeeksAgoMonday
                        + "&to=" + twoWeeksAgoMonday.plusDays(6),
                HttpMethod.GET, new HttpEntity<>(authHeaders(manager)), ReportResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().totalHours()).isEqualByComparingTo("9.00");
        assertThat(response.getBody().byPerson()).hasSize(2);
    }

    @Test
    void managerCannotReportOnATeamTheyDoNotManage() {
        Person realManager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person otherPerson = testDataFactory.createPerson(PersonRole.MEMBER);
        Team team = testDataFactory.createTeam(realManager);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/reports?teamId=" + team.getId() + "&from=" + thisMonday + "&to=" + thisMonday.plusDays(6),
                HttpMethod.GET, new HttpEntity<>(authHeaders(otherPerson)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void memberCannotReportOnSomeoneElsesData() {
        Person memberA = testDataFactory.createPerson(PersonRole.MEMBER);
        Person memberB = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/reports?personId=" + memberB.getId() + "&from=" + thisMonday + "&to=" + thisMonday.plusDays(6),
                HttpMethod.GET, new HttpEntity<>(authHeaders(memberA)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void toBeforeFromIsRejected() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/reports?from=" + thisMonday + "&to=" + thisMonday.minusDays(1),
                HttpMethod.GET, new HttpEntity<>(authHeaders(member)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private void createEntry(HttpHeaders headers, LocalDate date, Project project, Task task, String hours) {
        restTemplate.exchange(
                "/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(
                        new com.efforttracker.api.timesheets.dto.TimeEntryRequest(
                                date, project.getId(), task.getId(), new BigDecimal(hours), "work", WorkState.FINISHED),
                        headers),
                String.class);
    }
}
