package com.accident.system.report;

import com.accident.system.entity.Accident;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:report_test")
class ReportServiceTest {

    @Autowired
    private ReportService service;

    @Autowired
    private AccidentRepository repository;

    @Test
    void savesAndReloadsOneReport() {

        var request = new CreateAccidentRequest(
                AccidentType.COLLISION,
                Severity.SERIOUS,
                false,
                "Two cars",
                new BigDecimal("7.21"),
                new BigDecimal("79.84"));

        Accident saved = service.saveReport(42L, request);

        assertThat(saved.getId()).isNotNull();

        Accident loaded = repository.findById(saved.getId())
                .orElseThrow();

        assertThat(loaded.getReporterId()).isEqualTo(42L);
        assertThat(loaded.getType()).isEqualTo(AccidentType.COLLISION);
        assertThat(loaded.getSeverity()).isEqualTo(Severity.SERIOUS);
        assertThat(loaded.isInjured()).isFalse();
        assertThat(loaded.getDescription()).isEqualTo("Two cars");
        assertThat(loaded.getLatitude()).isEqualTo(7.21);
        assertThat(loaded.getLongitude()).isEqualTo(79.84);
        assertThat(loaded.getStatus()).isEqualTo(AccidentStatus.REPORTED);
        assertThat(loaded.getConfirmationCount()).isEqualTo(1);
        assertThat(loaded.getCreatedAt()).isNotNull();
    }
}