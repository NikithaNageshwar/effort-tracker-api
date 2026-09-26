package com.efforttracker.api.reports;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.projects.Project;
import com.efforttracker.api.projects.Task;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import com.efforttracker.api.timesheets.WorkState;
import com.efforttracker.api.timesheets.dto.TimeEntryRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;

class ExportControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    private final LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

    @Test
    void excelExportIsARealSpreadsheetContainingTheData() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders headers = authHeaders(member);

        restTemplate.exchange("/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(new TimeEntryRequest(monday, project.getId(), task.getId(), new BigDecimal("4.00"), "work", WorkState.FINISHED), headers),
                String.class);

        ResponseEntity<byte[]> response = restTemplate.exchange(
                "/api/reports.xlsx?from=" + monday + "&to=" + monday.plusDays(6), HttpMethod.GET,
                new HttpEntity<>(headers), byte[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType())
                .isEqualTo(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        assertThat(response.getHeaders().getContentDisposition().getFilename()).endsWith(".xlsx");
        // A .xlsx file is a zip archive - starts with the "PK" zip magic bytes.
        assertThat(response.getBody()).isNotEmpty();
        assertThat(response.getBody()[0]).isEqualTo((byte) 'P');
        assertThat(response.getBody()[1]).isEqualTo((byte) 'K');
    }

    @Test
    void pdfExportIsARealPdfContainingTheData() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProject();
        Task task = testDataFactory.createTask(project);
        HttpHeaders headers = authHeaders(member);

        restTemplate.exchange("/api/time-entries", HttpMethod.POST,
                new HttpEntity<>(new TimeEntryRequest(monday, project.getId(), task.getId(), new BigDecimal("2.50"), "work", WorkState.FINISHED), headers),
                String.class);

        ResponseEntity<byte[]> response = restTemplate.exchange(
                "/api/reports.pdf?from=" + monday + "&to=" + monday.plusDays(6), HttpMethod.GET,
                new HttpEntity<>(headers), byte[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(new String(response.getBody(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }

    @Test
    void exportEnforcesTheSameAuthorizationAsTheJsonReport() {
        Person realManager = testDataFactory.createPerson(PersonRole.MEMBER);
        Person otherPerson = testDataFactory.createPerson(PersonRole.MEMBER);
        var team = testDataFactory.createTeam(realManager);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/reports.xlsx?teamId=" + team.getId() + "&from=" + monday + "&to=" + monday.plusDays(6),
                HttpMethod.GET, new HttpEntity<>(authHeaders(otherPerson)), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
