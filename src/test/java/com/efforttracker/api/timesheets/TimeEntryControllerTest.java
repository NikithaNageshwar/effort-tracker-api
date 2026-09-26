package com.efforttracker.api.timesheets;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.projects.Project;
import com.efforttracker.api.projects.Task;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import com.efforttracker.api.timesheets.dto.DuplicateTimeEntryRequest;
import com.efforttracker.api.timesheets.dto.TimeEntryRequest;
import com.efforttracker.api.timesheets.dto.TimeEntryResponse;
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

class TimeEntryControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    @Test
    void memberCanRecordAnEntryAndSeeItInTheWeekView() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders headers = authHeaders(member);

        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        TimeEntryRequest request = new TimeEntryRequest(
                monday, project.getId(), task.getId(), new BigDecimal("3.50"), "Did some work", WorkState.FINISHED);

        ResponseEntity<TimeEntryResponse> createResponse = restTemplate.exchange(
                "/api/time-entries", HttpMethod.POST, new HttpEntity<>(request, headers), TimeEntryResponse.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<WeekViewResponse> weekResponse = restTemplate.exchange(
                "/api/time-entries/week?weekStart=" + monday, HttpMethod.GET,
                new HttpEntity<>(headers), WeekViewResponse.class);

        assertThat(weekResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(weekResponse.getBody().totalHours()).isEqualByComparingTo("3.50");
    }

    @Test
    void memberCannotSeeOrDeleteAnotherMembersEntry() {
        Person owner = testDataFactory.createPerson(PersonRole.MEMBER);
        Person intruder = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);

        TimeEntryResponse entry = restTemplate.exchange(
                "/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(
                        new TimeEntryRequest(
                                LocalDate.now(), project.getId(), task.getId(),
                                new BigDecimal("2.00"), "Owner's work", WorkState.IN_PROGRESS),
                        authHeaders(owner)),
                TimeEntryResponse.class).getBody();

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/time-entries/" + entry.id(), HttpMethod.DELETE,
                new HttpEntity<>(authHeaders(intruder)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void duplicatingAnEntryCopiesItToANewDate() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders headers = authHeaders(member);

        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        TimeEntryResponse original = restTemplate.exchange(
                "/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(
                        new TimeEntryRequest(monday, project.getId(), task.getId(), new BigDecimal("1.00"), "Standup", WorkState.FINISHED),
                        headers),
                TimeEntryResponse.class).getBody();

        ResponseEntity<TimeEntryResponse> duplicateResponse = restTemplate.exchange(
                "/api/time-entries/" + original.id() + "/duplicate", HttpMethod.POST,
                new HttpEntity<>(new DuplicateTimeEntryRequest(monday.plusDays(1)), headers),
                TimeEntryResponse.class);

        assertThat(duplicateResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(duplicateResponse.getBody().entryDate()).isEqualTo(monday.plusDays(1));
        assertThat(duplicateResponse.getBody().description()).isEqualTo("Standup");
        assertThat(duplicateResponse.getBody().id()).isNotEqualTo(original.id());
    }

    @Test
    void historyReturnsEntriesAcrossAnArbitraryDateRangeNotJustOneWeek() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders headers = authHeaders(member);

        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate twoWeeksAgo = monday.minusWeeks(2);
        restTemplate.exchange("/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(new TimeEntryRequest(twoWeeksAgo, project.getId(), task.getId(), new BigDecimal("2.00"), "old work", WorkState.FINISHED), headers),
                TimeEntryResponse.class);
        restTemplate.exchange("/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(new TimeEntryRequest(monday, project.getId(), task.getId(), new BigDecimal("3.00"), "recent work", WorkState.FINISHED), headers),
                TimeEntryResponse.class);

        ResponseEntity<TimeEntryResponse[]> response = restTemplate.exchange(
                "/api/time-entries?from=" + twoWeeksAgo + "&to=" + monday.plusDays(6), HttpMethod.GET,
                new HttpEntity<>(headers), TimeEntryResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    void weekStartMustBeAMonday() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        LocalDate tuesday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.TUESDAY));

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/time-entries/week?weekStart=" + tuesday, HttpMethod.GET,
                new HttpEntity<>(authHeaders(member)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
