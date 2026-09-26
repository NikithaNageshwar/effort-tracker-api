package com.efforttracker.api.security;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.security.dto.LoginRequest;
import com.efforttracker.api.security.dto.LoginResponse;
import com.efforttracker.api.support.IntegrationTest;
import com.efforttracker.api.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class AuthControllerTest extends IntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;

    @Test
    void logsInWithCorrectCredentials() {
        Person person = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<LoginResponse> response = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(person.getEmail(), TestDataFactory.DEFAULT_PASSWORD),
                LoginResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isNotBlank();
        assertThat(response.getBody().personId()).isEqualTo(person.getId());
        assertThat(response.getBody().role()).isEqualTo("MEMBER");
    }

    @Test
    void rejectsWrongPassword() {
        Person person = testDataFactory.createPerson(PersonRole.MEMBER);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(person.getEmail(), "wrong-password"),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsUnknownEmail() {
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("nobody@example.com", "whatever"),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void protectedEndpointRejectsRequestsWithoutAToken() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/projects", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
