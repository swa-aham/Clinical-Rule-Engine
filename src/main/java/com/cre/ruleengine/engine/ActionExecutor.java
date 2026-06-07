package com.cre.ruleengine.engine;

import com.cre.dto.PatientEventMessage;
import com.cre.entity.Rule;
import com.cre.entity.RuleAction;
import com.cre.entity.TriggeredAction;
import com.cre.repository.TriggeredActionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Executes actions for matched rules and persists them to triggered_actions.
 *
 * Currently all actions are "logged" (no external calls).
 * In production you would dispatch to downstream services here.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ActionExecutor {

    private final TriggeredActionRepository triggeredActionRepository;

    /**
     * Execute all actions for the given matched rule.
     *
     * @return list of persisted TriggeredAction records
     */
    public List<TriggeredAction> execute(PatientEventMessage event, Rule matchedRule) {
        List<TriggeredAction> fired = new ArrayList<>();

        for (RuleAction ruleAction : matchedRule.getActions()) {
            log.info("Executing action: {} = '{}' for patient={} event={}",
                    ruleAction.getActionType(), ruleAction.getActionValue(),
                    event.getPatientId(), event.getEventId());

            dispatchAction(ruleAction.getActionType(), ruleAction.getActionValue(), event);

            TriggeredAction ta = TriggeredAction.builder()
                    .eventId(event.getEventId())
                    .patientId(event.getPatientId())
                    .ruleId(matchedRule.getId())
                    .ruleName(matchedRule.getName())
                    .actionType(ruleAction.getActionType().name())
                    .actionValue(ruleAction.getActionValue())
                    .build();

            fired.add(triggeredActionRepository.save(ta));
        }

        return fired;
    }

    /**
     * Dispatch point for action types. Extend this switch to integrate
     * external systems (EHR, notification service, etc.).
     */
    private void dispatchAction(RuleAction.ActionType type, String value, PatientEventMessage event) {
        switch (type) {
            case ADD_CPT_CODE ->
                log.info("[ACTION] ADD_CPT_CODE {} → patient {}", value, event.getPatientId());
            case ADD_ICD_CODE ->
                log.info("[ACTION] ADD_ICD_CODE {} → patient {}", value, event.getPatientId());
            case CREATE_ALERT ->
                log.info("[ACTION] CREATE_ALERT '{}' → patient {}", value, event.getPatientId());
            case CREATE_REFERRAL ->
                log.info("[ACTION] CREATE_REFERRAL '{}' → patient {}", value, event.getPatientId());
            default ->
                log.warn("[ACTION] Unknown action type: {}", type);
        }
    }
}
