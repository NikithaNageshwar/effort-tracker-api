package com.efforttracker.api.people;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonRepository extends JpaRepository<Person, Long> {
    Optional<Person> findByEmailIgnoreCase(String email);
    boolean existsByRole(PersonRole role);
    List<Person> findByTeamId(Long teamId);
}
