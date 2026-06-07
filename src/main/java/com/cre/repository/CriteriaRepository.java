package com.cre.repository;

import com.cre.entity.Criteria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CriteriaRepository extends JpaRepository<Criteria, Long> {
    Optional<Criteria> findByName(String name);
    boolean existsByName(String name);
}
