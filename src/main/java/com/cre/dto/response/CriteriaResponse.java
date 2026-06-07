package com.cre.dto.response;

import com.cre.entity.Criteria;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CriteriaResponse {
    private Long id;
    private String name;
    private String description;
    private String fieldName;
    private Criteria.Operator operator;
    private Criteria.DataType dataType;
    private String value;
    private String value2;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
