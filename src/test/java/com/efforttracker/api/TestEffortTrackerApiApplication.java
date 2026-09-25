package com.efforttracker.api;

import org.springframework.boot.SpringApplication;

public class TestEffortTrackerApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(EffortTrackerApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
