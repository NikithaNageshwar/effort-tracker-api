package com.efforttracker.api.people;

import com.efforttracker.api.people.dto.PersonCreateRequest;
import com.efforttracker.api.people.dto.PersonResponse;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class PersonControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    @Test
    void adminCanCreateAPerson() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);

        ResponseEntity<PersonResponse> response = restTemplate.exchange(
                "/api/people", HttpMethod.POST,
                new HttpEntity<>(
                        new PersonCreateRequest("Jordan Lee", "jordan@example.com", "Password123!", PersonRole.MEMBER),
                        authHeaders(admin)),
                PersonResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().email()).isEqualTo("jordan@example.com");
        assertThat(response.getBody().role()).isEqualTo(PersonRole.MEMBER);
    }

    @Test
    void nonAdminCannotCreateAPerson() {
        Person member = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/people", HttpMethod.POST,
                new HttpEntity<>(
                        new PersonCreateRequest("Jordan Lee", "jordan2@example.com", "Password123!", PersonRole.MEMBER),
                        authHeaders(member)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminCanFetchOnePersonById() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);
        Person target = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<PersonResponse> response = restTemplate.exchange(
                "/api/people/" + target.getId(), HttpMethod.GET, new HttpEntity<>(authHeaders(admin)), PersonResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().id()).isEqualTo(target.getId());
    }

    @Test
    void creatingAPersonWithADuplicateEmailIsRejected() {
        Person admin = testDataFactory.createPerson(PersonRole.ADMIN);
        Person existing = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/people", HttpMethod.POST,
                new HttpEntity<>(
                        new PersonCreateRequest("Someone Else", existing.getEmail(), "Password123!", PersonRole.MEMBER),
                        authHeaders(admin)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
