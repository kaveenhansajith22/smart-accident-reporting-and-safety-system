package com.accident.system.report;

import com.accident.system.entity.Accident;
import com.accident.system.entity.User;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:confirmation_test")
@AutoConfigureMockMvc
class AccidentConfirmationTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired AccidentRepository accidents;
    @Autowired AccidentConfirmationRepository confirmations;

    private User reporter;
    private User witness;
    private Long id;

    @BeforeEach
    void createReport() {
        reporter = users.findByEmail("citizen@demo.com").orElseThrow();
        witness = users.findByEmail("volunteer@demo.com").orElseThrow();
        Accident accident = new Accident();
        accident.setReporterId(reporter.getId());
        id = accidents.save(accident).getId();
    }

    private MockHttpServletRequestBuilder confirm(Long accidentId, User user) {
        var token = UsernamePasswordAuthenticationToken.authenticated(user, null, List.of());
        return post("/api/accidents/{id}/confirm", accidentId).with(authentication(token));
    }

    private int savedCount() {
        return accidents.findById(id).orElseThrow().getConfirmationCount();
    }

    @Test
    void witnessCountsOnceAndMapShowsNewCount() throws Exception {
        mvc.perform(confirm(id, witness))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmationCount").value(2));

        mvc.perform(confirm(id, witness))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertThat(confirmations.existsByAccidentIdAndUserId(id, witness.getId())).isTrue();
        assertThat(savedCount()).isEqualTo(2);
        mvc.perform(get("/api/accidents/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.intValue()))
                .andExpect(jsonPath("$[0].confirmationCount").value(2));
    }

    @Test
    void reporterAlreadyCounts() throws Exception {
        mvc.perform(confirm(id, reporter)).andExpect(status().isConflict());
        assertThat(savedCount()).isOne();
        assertThat(confirmations.existsByAccidentIdAndUserId(id, reporter.getId())).isFalse();
    }

    @Test
    void requiresCitizenLogin() throws Exception {
        mvc.perform(post("/api/accidents/{id}/confirm", id)).andExpect(status().isUnauthorized());
        User admin = users.findByEmail("admin@demo.com").orElseThrow();
        mvc.perform(confirm(id, admin)).andExpect(status().isForbidden());
        assertThat(savedCount()).isOne();
    }

    @Test
    void missingReportReturnsNotFound() throws Exception {
        mvc.perform(confirm(-1L, witness)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @EnumSource(value = AccidentStatus.class, names = {"RESOLVED", "FALSE_ALARM"})
    void rejectsClosedReports(AccidentStatus state) throws Exception {
        Accident accident = accidents.findById(id).orElseThrow();
        accident.setStatus(state);
        accidents.save(accident);
        mvc.perform(confirm(id, witness)).andExpect(status().isConflict());
        assertThat(savedCount()).isOne();
        assertThat(confirmations.existsByAccidentIdAndUserId(id, witness.getId())).isFalse();
    }

    @Test
    void concurrentWitnessesAndOneRetryCountOnlyTwice() throws Exception {
        // Use a separate reporter so both demo citizens can be witnesses.
        Accident accident = accidents.findById(id).orElseThrow();
        accident.setReporterId(999L);
        accident.setStatus(AccidentStatus.IN_PROGRESS);
        accidents.save(accident);

        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(3)) {
            var requests = List.of(reporter, witness, witness).stream()
                    .map(user -> pool.submit(() -> {
                        start.await();
                        return mvc.perform(confirm(id, user)).andReturn().getResponse().getStatus();
                    })).toList();
            start.countDown();
            var results = new java.util.ArrayList<Integer>();
            for (var request : requests) {
                results.add(request.get(10, TimeUnit.SECONDS));
            }
            assertThat(results).containsExactlyInAnyOrder(200, 200, 409);
        }
        assertThat(savedCount()).isEqualTo(3);
        assertThat(confirmations.existsByAccidentIdAndUserId(id, reporter.getId())).isTrue();
        assertThat(confirmations.existsByAccidentIdAndUserId(id, witness.getId())).isTrue();
    }
}
