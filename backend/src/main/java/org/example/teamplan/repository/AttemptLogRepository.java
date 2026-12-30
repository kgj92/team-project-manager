package org.example.teamplan.repository;

import java.time.Instant;

import org.example.teamplan.entity.AttemptLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttemptLogRepository extends JpaRepository<AttemptLog, Long> {

    long countByAttemptTypeAndAttemptKeyAndCreatedAtAfter(String attemptType, String attemptKey, Instant after);

    void deleteByAttemptKey(String attemptKey);
}
