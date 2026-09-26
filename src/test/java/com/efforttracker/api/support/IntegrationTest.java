package com.efforttracker.api.support;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.security.dto.LoginRequest;
import com.efforttracker.api.security.dto.LoginResponse;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

// Every domain's *ControllerTest extends this: real HTTP calls against a
// real Postgres (the "test" profile's dedicated local database - see
// application-test.yml), never a mocked repository or a direct
// service-method call. Tables are truncated before each test so tests
// don't see each other's data.
//
// As of Spring Boot 4, TestRestTemplate is no longer auto-registered just
// from webEnvironment = RANDOM_PORT the way it was in Boot 3 - it needs this
// annotation to opt in, the same way @AutoConfigureMockMvc does for MockMvc.
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTest {

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired
    private DataSource dataSource;

    @BeforeEach
    void cleanDatabase() throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(
                    "TRUNCATE TABLE weeks, time_entries, tasks, projects, teams, people RESTART IDENTITY CASCADE");
        }
    }

    protected HttpHeaders authHeaders(Person person) {
        ResponseEntity<LoginResponse> response = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(person.getEmail(), TestDataFactory.DEFAULT_PASSWORD),
                LoginResponse.class);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(response.getBody().token());
        return headers;
    }
}
