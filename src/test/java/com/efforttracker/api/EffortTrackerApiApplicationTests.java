package com.efforttracker.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// Uses the "test" profile's real local Postgres (see application-test.yml)
// rather than the generated TestcontainersConfiguration, since this project
// runs its test suite against native Postgres for now - see IntegrationTest.
@ActiveProfiles("test")
@SpringBootTest
class EffortTrackerApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
