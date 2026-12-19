package com.accident.system.report;

import com.accident.system.entity.Accident;
import com.accident.system.entity.User;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.AccidentType;
import com.accident.system.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:duplicate_test")
@AutoConfigureMockMvc
@Transactional
class DuplicateWarningTest {

    @Autowired MockMvc mvc;
    @Autowired AccidentRepository accidents;
    @Autowired UserRepository users;

    private User reporter;
    private User witness;
    private final LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).withNano(0);

    @BeforeEach
    void setup() {
        reporter = users.findByEmail("citizen@demo.com").orElseThrow();
        witness = users.findByEmail("volunteer@demo.com").orElseThrow();
    }

    private Accident existing(double latitude, int minutesAgo, AccidentStatus status) {
        Accident accident = new Accident();
        accident.setReporterId(reporter.getId());
        accident.setLatitude(latitude);
        accident.setLongitude(79.84);
        accident.setStatus(status);
        accident.setType(AccidentType.COLLISION);
        accident.setCreatedAt(now.minusMinutes(minutesAgo));
        accident.setDescription("Private details");
        accident.setPhotoUrl("private.jpg");
        return accidents.save(accident);
    }

    private MockHttpServletRequestBuilder asCitizen(MockHttpServletRequestBuilder request, User citizen) {
        var token = UsernamePasswordAuthenticationToken.authenticated(citizen, null, List.of());
        return request.with(authentication(token));
    }

    private MockHttpServletRequestBuilder report(User citizen) {
        return asCitizen(post("/api/accidents"), citizen)
                .contentType("application/json")
                .content("""
                        {"type":"COLLISION","severity":"SERIOUS","injured":true,
                         "latitude":7,"longitude":79.84}
                        """);
    }

    @Test
    void warnsAboutClosestWithoutSavingOrRevealingPrivateFields() throws Exception {
        Accident near = existing(7.0005, 9, AccidentStatus.IN_PROGRESS);
        existing(7.0008, 1, AccidentStatus.REPORTED);

        mvc.perform(report(witness))
                .andExpect(status().isConflict())
                .andExpect(content().json("""
                        {"message":"An accident was reported nearby. Is this the same accident?",
                         "accidentId":%d,"type":"COLLISION","distanceMeters":56,"canConfirm":true}
                        """.formatted(near.getId()), JsonCompareMode.STRICT));
        assertThat(accidents.count()).isEqualTo(2);
        assertThat(near.getConfirmationCount()).isOne();
    }

    @Test
    void canConfirmInsteadOfCreatingAndCannotConfirmTwice() throws Exception {
        var accident = existing(7, 2, AccidentStatus.REPORTED);
        mvc.perform(report(witness)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.canConfirm").value(true));
        mvc.perform(asCitizen(post("/api/accidents/{id}/confirm", accident.getId()), witness))
                .andExpect(status().isOk()).andExpect(jsonPath("$.confirmationCount").value(2));
        mvc.perform(report(witness)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.canConfirm").value(false));
        assertThat(accidents.count()).isOne();
    }

    @Test
    void originalReporterCanSubmitAnotherAccident() throws Exception {
        existing(7, 1, AccidentStatus.REPORTED);
        mvc.perform(report(reporter)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.canConfirm").value(false));
        mvc.perform(report(reporter).param("reportAnyway", "true"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());
        assertThat(accidents.count()).isEqualTo(2);
    }

    @Test
    void outsideRadiusEvenThoughRoundedDistanceIs100() throws Exception {
        existing(7.0009, 1, AccidentStatus.REPORTED); // About 100.08 metres.
        mvc.perform(report(witness)).andExpect(status().isCreated());
    }

    @Test
    void ignoresOldAndFutureReports() throws Exception {
        existing(7, 11, AccidentStatus.REPORTED);
        existing(7, -2, AccidentStatus.REPORTED);
        mvc.perform(report(witness)).andExpect(status().isCreated());
    }

    @Test
    void includesExactlyTenMinutesAndPrefersNewestOnTie() throws Exception {
        var oldest = existing(7, 10, AccidentStatus.REPORTED);
        var newest = existing(7, 1, AccidentStatus.REPORTED);
        assertThat(accidents.findRecentActive(now.minusMinutes(10), now)).containsExactly(newest, oldest);
        mvc.perform(report(witness)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.accidentId").value(newest.getId().intValue()));
    }

    @ParameterizedTest
    @EnumSource(value = AccidentStatus.class, names = {"RESOLVED", "FALSE_ALARM"})
    void ignoresInactiveReports(AccidentStatus status) throws Exception {
        existing(7, 1, status);
        mvc.perform(report(witness)).andExpect(status().isCreated());
    }

    @Test
    void overrideStillRequiresCitizen() throws Exception {
        User admin = users.findByEmail("admin@demo.com").orElseThrow();
        mvc.perform(report(admin).param("reportAnyway", "true")).andExpect(status().isForbidden());
        assertThat(accidents.count()).isZero();
    }
}
