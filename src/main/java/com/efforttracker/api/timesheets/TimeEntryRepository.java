package com.efforttracker.api.timesheets;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimeEntryRepository extends JpaRepository<TimeEntry, Long> {
    List<TimeEntry> findByPersonIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
            Long personId, LocalDate start, LocalDate end);

    Optional<TimeEntry> findByIdAndPersonId(Long id, Long personId);
}
