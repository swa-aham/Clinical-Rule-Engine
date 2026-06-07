package com.cre.service;

import com.cre.dto.request.CriteriaRequest;
import com.cre.dto.response.CriteriaResponse;
import com.cre.entity.Criteria;
import com.cre.exception.DuplicateResourceException;
import com.cre.exception.ResourceNotFoundException;
import com.cre.repository.CriteriaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CriteriaService Tests")
class CriteriaServiceTest {

    @Mock
    private CriteriaRepository criteriaRepository;

    @InjectMocks
    private CriteriaService criteriaService;

    @Test
    @DisplayName("Create criteria successfully")
    void create_criteria_success() {
        CriteriaRequest req = CriteriaRequest.builder()
                .name("SystolicBP >= 140").fieldName("systolicBP")
                .operator(Criteria.Operator.GREATER_THAN_EQUAL)
                .dataType(Criteria.DataType.NUMBER).value("140").build();

        when(criteriaRepository.existsByName("SystolicBP >= 140")).thenReturn(false);
        when(criteriaRepository.save(any())).thenAnswer(inv -> {
            Criteria c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CriteriaResponse resp = criteriaService.create(req);

        assertThat(resp.getId()).isEqualTo(1L);
        assertThat(resp.getName()).isEqualTo("SystolicBP >= 140");
        assertThat(resp.getOperator()).isEqualTo(Criteria.Operator.GREATER_THAN_EQUAL);
        verify(criteriaRepository).save(any(Criteria.class));
    }

    @Test
    @DisplayName("Create criteria throws on duplicate name")
    void create_criteria_duplicate_throws() {
        when(criteriaRepository.existsByName(anyString())).thenReturn(true);

        CriteriaRequest req = CriteriaRequest.builder()
                .name("Duplicate").fieldName("field")
                .operator(Criteria.Operator.EQUALS)
                .dataType(Criteria.DataType.STRING).value("x").build();

        assertThatThrownBy(() -> criteriaService.create(req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    @DisplayName("FindById throws when not found")
    void find_by_id_throws_when_missing() {
        when(criteriaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> criteriaService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("FindAll returns mapped responses")
    void find_all_returns_list() {
        Criteria c = Criteria.builder().id(1L).name("Age 18-75").fieldName("age")
                .operator(Criteria.Operator.BETWEEN).dataType(Criteria.DataType.NUMBER)
                .value("18").value2("75").build();
        when(criteriaRepository.findAll()).thenReturn(List.of(c));

        List<CriteriaResponse> results = criteriaService.findAll();
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getValue2()).isEqualTo("75");
    }
}
