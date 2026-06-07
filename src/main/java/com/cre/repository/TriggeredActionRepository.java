package com.cre.repository;

import com.cre.entity.TriggeredAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TriggeredActionRepository extends JpaRepository<TriggeredAction, Long> {
    List<TriggeredAction> findByPatientIdOrderByTriggeredAtDesc(String patientId);
    List<TriggeredAction> findByEventId(String eventId);
    Page<TriggeredAction> findAllByOrderByTriggeredAtDesc(Pageable pageable);
}
