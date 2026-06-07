package com.cre.service;

import com.cre.dto.request.CriteriaRequest;
import com.cre.dto.response.CriteriaResponse;
import com.cre.entity.Criteria;
import com.cre.exception.DuplicateResourceException;
import com.cre.exception.ResourceNotFoundException;
import com.cre.repository.CriteriaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CriteriaService {

    private final CriteriaRepository criteriaRepository;

    @Transactional
    public CriteriaResponse create(CriteriaRequest req) {
        if (criteriaRepository.existsByName(req.getName())) {
            throw new DuplicateResourceException("Criteria with name '" + req.getName() + "' already exists");
        }
        Criteria criteria = Criteria.builder()
                .name(req.getName())
                .description(req.getDescription())
                .fieldName(req.getFieldName())
                .operator(req.getOperator())
                .dataType(req.getDataType())
                .value(req.getValue())
                .value2(req.getValue2())
                .build();
        return toResponse(criteriaRepository.save(criteria));
    }

    @Transactional
    public CriteriaResponse update(Long id, CriteriaRequest req) {
        Criteria criteria = findById(id);
        // Allow renaming only if the new name isn't taken by someone else
        if (!criteria.getName().equals(req.getName()) && criteriaRepository.existsByName(req.getName())) {
            throw new DuplicateResourceException("Criteria with name '" + req.getName() + "' already exists");
        }
        criteria.setName(req.getName());
        criteria.setDescription(req.getDescription());
        criteria.setFieldName(req.getFieldName());
        criteria.setOperator(req.getOperator());
        criteria.setDataType(req.getDataType());
        criteria.setValue(req.getValue());
        criteria.setValue2(req.getValue2());
        return toResponse(criteriaRepository.save(criteria));
    }

    @Transactional(readOnly = true)
    public List<CriteriaResponse> findAll() {
        return criteriaRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CriteriaResponse findByIdResponse(Long id) {
        return toResponse(findById(id));
    }

    public Criteria findById(Long id) {
        return criteriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Criteria not found with id: " + id));
    }

    private CriteriaResponse toResponse(Criteria c) {
        return CriteriaResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .fieldName(c.getFieldName())
                .operator(c.getOperator())
                .dataType(c.getDataType())
                .value(c.getValue())
                .value2(c.getValue2())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
