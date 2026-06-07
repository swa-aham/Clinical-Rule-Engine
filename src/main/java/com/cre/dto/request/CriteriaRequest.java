package com.cre.dto.request;

import com.cre.entity.Criteria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CriteriaRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    @NotBlank(message = "fieldName is required")
    private String fieldName;

    @NotNull(message = "Operator is required")
    private Criteria.Operator operator;

    @NotNull(message = "DataType is required")
    private Criteria.DataType dataType;

    @NotBlank(message = "Value is required")
    private String value;

    private String value2;  // required only when operator = BETWEEN
}
