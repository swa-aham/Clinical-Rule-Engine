package com.cre.repository;

import com.cre.entity.PatientEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientEventRepository extends JpaRepository<PatientEvent, Long> {
    Optional<PatientEvent> findByEventId(String eventId);
    List<PatientEvent> findByPatientIdOrderByReceivedAtDesc(String patientId);
}
