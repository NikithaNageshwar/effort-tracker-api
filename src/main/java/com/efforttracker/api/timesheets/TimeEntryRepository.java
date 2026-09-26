package com.efforttracker.api.timesheets;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimeEntryRepository extends JpaRepository<TimeEntry, Long> {
    List<TimeEntry> findByPersonIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
            Long personId, LocalDate start, LocalDate end);

    Optional<TimeEntry> findByIdAndPersonId(Long id, Long personId);

    // personIds is always a concrete, already-authorized list (never "all
    // people") - the caller resolves scope before this query ever runs.
    @Query("SELECT t FROM TimeEntry t WHERE t.person.id IN :personIds "
            + "AND t.entryDate BETWEEN :from AND :to "
            + "AND (:projectId IS NULL OR t.project.id = :projectId) "
            + "ORDER BY t.entryDate ASC, t.id ASC")
    List<TimeEntry> findForReport(
            @Param("personIds") List<Long> personIds,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("projectId") Long projectId);
}
