package com.efforttracker.api.timesheets;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WeekRepository extends JpaRepository<Week, Long> {
    Optional<Week> findByPersonIdAndWeekStart(Long personId, LocalDate weekStart);
    List<Week> findByPersonIdInAndWeekStart(List<Long> personIds, LocalDate weekStart);
    List<Week> findByPersonIdInAndWeekStartIn(List<Long> personIds, List<LocalDate> weekStarts);
}
