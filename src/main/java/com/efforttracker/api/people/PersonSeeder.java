package com.efforttracker.api.people;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// There is no signup endpoint anywhere in this API, on purpose - an open
// registration route would let anyone hand themselves the ADMIN role. The
// only way in is this seeder creating the first admin account, or an admin
// creating further people once the admin UI (stage 4) exists.
@Slf4j
@Component
public class PersonSeeder implements ApplicationRunner {

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;
    private final String seedEmail;
    private final String seedPassword;

    public PersonSeeder(
            PersonRepository personRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin-seed.email}") String seedEmail,
            @Value("${app.admin-seed.password}") String seedPassword) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEmail = seedEmail;
        this.seedPassword = seedPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (personRepository.existsByRole(PersonRole.ADMIN)) {
            return;
        }
        Person admin = new Person();
        admin.setFullName("Administrator");
        admin.setEmail(seedEmail);
        admin.setPasswordHash(passwordEncoder.encode(seedPassword));
        admin.setRole(PersonRole.ADMIN);
        admin.setActive(true);
        personRepository.save(admin);
        log.warn("Seeded default admin account ({}). Change its password after first login.", seedEmail);
    }
}
