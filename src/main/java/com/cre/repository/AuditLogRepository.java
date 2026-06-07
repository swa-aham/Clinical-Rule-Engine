package com.cre.repository;

import com.cre.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByPatientIdOrderByProcessedAtDesc(String patientId);
    Optional<AuditLog> findByEventId(String eventId);
    Page<AuditLog> findAllByOrderByProcessedAtDesc(Pageable pageable);
}
