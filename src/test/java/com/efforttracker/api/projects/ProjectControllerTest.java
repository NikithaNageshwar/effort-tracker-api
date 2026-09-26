package com.efforttracker.api.projects;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.projects.dto.ProjectCreateRequest;
import com.efforttracker.api.projects.dto.ProjectResponse;
import com.efforttracker.api.projects.dto.ProjectUpdateRequest;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    @Test
    void adminCanCreateAndUpdateAProject() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);
        HttpHeaders headers = authHeaders(admin);

        ResponseEntity<ProjectResponse> createResponse = restTemplate.exchange(
                "/api/projects", HttpMethod.POST,
                new HttpEntity<>(new ProjectCreateRequest("Website Redesign"), headers),
                ProjectResponse.class);

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long projectId = createResponse.getBody().id();

        ResponseEntity<ProjectResponse> updateResponse = restTemplate.exchange(
                "/api/projects/" + projectId, HttpMethod.PATCH,
                new HttpEntity<>(new ProjectUpdateRequest("Website Redesign v2", true), headers),
                ProjectResponse.class);

        assertThat(updateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updateResponse.getBody().name()).isEqualTo("Website Redesign v2");
    }

    @Test
    void nonAdminCannotCreateAProject() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/projects", HttpMethod.POST,
                new HttpEntity<>(new ProjectCreateRequest("Should Not Work"), authHeaders(member)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void creatingADuplicateNameIsRejected() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);
        testDataFactory.createProjectNamed("Duplicate Name");

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/projects", HttpMethod.POST,
                new HttpEntity<>(new ProjectCreateRequest("Duplicate Name"), authHeaders(admin)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void anyAuthenticatedPersonCanFetchOneProjectById() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        Project project = testDataFactory.createProjectNamed("Fetch Me");

        ResponseEntity<ProjectResponse> response = restTemplate.exchange(
                "/api/projects/" + project.getId(), HttpMethod.GET, new HttpEntity<>(authHeaders(member)), ProjectResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().name()).isEqualTo("Fetch Me");
    }

    @Test
    void anyAuthenticatedPersonCanListProjects() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);
        testDataFactory.createProject();

        ResponseEntity<ProjectResponse[]> response = restTemplate.exchange(
                "/api/projects", HttpMethod.GET,
                new HttpEntity<>(authHeaders(member)),
                ProjectResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
    }
}
