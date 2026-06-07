package com.cre.repository;

import com.cre.entity.Rule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RuleRepository extends JpaRepository<Rule, Long> {

    Optional<Rule> findByName(String name);
    boolean existsByName(String name);

    /**
     * Load all active rules whose eventType matches OR is null (applies to all events).
     * Ordered by priority DESC so high-priority rules are evaluated first.
     */
    @Query("SELECT r FROM Rule r WHERE r.isActive = true AND (r.eventType = :eventType OR r.eventType IS NULL) ORDER BY r.priority DESC")
    List<Rule> findActiveRulesForEventType(String eventType);

    List<Rule> findByIsActiveTrue();
}
