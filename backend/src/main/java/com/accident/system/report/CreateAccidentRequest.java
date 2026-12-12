package com.accident.system.report;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateAccidentRequest(
        @NotNull AccidentType type,
        @NotNull Severity severity,
        @NotNull Boolean injured,
        String description,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude
) {
}
