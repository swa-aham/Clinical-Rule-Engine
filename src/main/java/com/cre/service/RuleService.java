package com.cre.service;

import com.cre.dto.request.RuleRequest;
import com.cre.dto.response.CriteriaResponse;
import com.cre.dto.response.RuleResponse;
import com.cre.entity.*;
import com.cre.exception.DuplicateResourceException;
import com.cre.exception.ResourceNotFoundException;
import com.cre.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class RuleService {

    private final RuleRepository ruleRepository;
    private final CriteriaService criteriaService;

    @Transactional
    public RuleResponse create(RuleRequest req) {
        if (ruleRepository.existsByName(req.getName())) {
            throw new DuplicateResourceException("Rule '" + req.getName() + "' already exists");
        }

        Rule rule = Rule.builder()
                .name(req.getName())
                .description(req.getDescription())
                .logicType(req.getLogicType())
                .priority(req.getPriority() != null ? req.getPriority() : 0)
                .eventType(req.getEventType())
                .isActive(false)
                .conditions(new ArrayList<>())
                .actions(new ArrayList<>())
                .build();

        // Attach conditions
        AtomicInteger order = new AtomicInteger(0);
        req.getCriteriaIds().forEach(criteriaId -> {
            Criteria criteria = criteriaService.findById(criteriaId);
            RuleCondition condition = RuleCondition.builder()
                    .rule(rule)
                    .criteria(criteria)
                    .displayOrder(order.getAndIncrement())
                    .build();
            rule.getConditions().add(condition);
        });

        // Attach actions
        AtomicInteger actionOrder = new AtomicInteger(0);
        req.getActions().forEach(ar -> {
            RuleAction action = RuleAction.builder()
                    .rule(rule)
                    .actionType(ar.getActionType())
                    .actionValue(ar.getActionValue())
                    .displayOrder(actionOrder.getAndIncrement())
                    .build();
            rule.getActions().add(action);
        });

        return toResponse(ruleRepository.save(rule));
    }

    @Transactional
    public RuleResponse activate(Long id) {
        Rule rule = findById(id);
        rule.setIsActive(true);
        log.info("Rule '{}' activated", rule.getName());
        return toResponse(ruleRepository.save(rule));
    }

    @Transactional
    public RuleResponse deactivate(Long id) {
        Rule rule = findById(id);
        rule.setIsActive(false);
        log.info("Rule '{}' deactivated", rule.getName());
        return toResponse(ruleRepository.save(rule));
    }

    @Transactional(readOnly = true)
    public List<RuleResponse> findAll() {
        return ruleRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RuleResponse findByIdResponse(Long id) {
        return toResponse(findById(id));
    }

    private Rule findById(Long id) {
        return ruleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rule not found with id: " + id));
    }

    private RuleResponse toResponse(Rule r) {
        List<CriteriaResponse> criteriaResponses = r.getConditions().stream()
                .map(rc -> {
                    Criteria c = rc.getCriteria();
                    return CriteriaResponse.builder()
                            .id(c.getId()).name(c.getName()).description(c.getDescription())
                            .fieldName(c.getFieldName()).operator(c.getOperator())
                            .dataType(c.getDataType()).value(c.getValue()).value2(c.getValue2())
                            .createdAt(c.getCreatedAt()).updatedAt(c.getUpdatedAt())
                            .build();
                }).toList();

        List<RuleResponse.ActionResponse> actionResponses = r.getActions().stream()
                .map(a -> RuleResponse.ActionResponse.builder()
                        .id(a.getId()).actionType(a.getActionType())
                        .actionValue(a.getActionValue()).displayOrder(a.getDisplayOrder())
                        .build())
                .toList();

        return RuleResponse.builder()
                .id(r.getId()).name(r.getName()).description(r.getDescription())
                .logicType(r.getLogicType()).isActive(r.getIsActive())
                .priority(r.getPriority()).eventType(r.getEventType())
                .criteria(criteriaResponses).actions(actionResponses)
                .createdAt(r.getCreatedAt()).updatedAt(r.getUpdatedAt())
                .build();
    }
}
