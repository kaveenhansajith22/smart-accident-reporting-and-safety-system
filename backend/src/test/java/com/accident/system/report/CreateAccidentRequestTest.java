package com.accident.system.report;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CreateAccidentRequestTest {
    @Test
    void acceptsFalseAndCoordinatesOnTheBoundary() {
        assertThat(invalidFields(request(false, "-90", "180"))).isEmpty();
        assertThat(invalidFields(request(false, "90", "-180"))).isEmpty();
    }

    @Test
    void rejectsCoordinatesOutsideTheAllowedRanges() {
        assertThat(invalidFields(request(true, "90.01", "-180.01")))
                .containsExactlyInAnyOrder("latitude", "longitude");
        assertThat(invalidFields(request(true, "-90.01", "180.01")))
                .containsExactlyInAnyOrder("latitude", "longitude");
    }

    @Test
    void requiresTheFieldsThatDescribeTheAccidentAndItsLocation() {
        var request = new CreateAccidentRequest(null, null, null, null, null, null);

        assertThat(invalidFields(request))
                .containsExactlyInAnyOrder("type", "severity", "injured", "latitude", "longitude");
    }

    private static CreateAccidentRequest request(Boolean injured, String latitude, String longitude) {
        return new CreateAccidentRequest(AccidentType.COLLISION, Severity.SERIOUS, injured,
                null, new BigDecimal(latitude), new BigDecimal(longitude));
    }

    private static List<String> invalidFields(CreateAccidentRequest request) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(request).stream()
                    .map(violation -> violation.getPropertyPath().toString())
                    .toList();
        }
    }
}
