package com.accident.system.report;

import com.accident.system.entity.User;
import com.accident.system.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:controller_test")
@AutoConfigureMockMvc
@Transactional
class ReportControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserRepository users;

    @Autowired
    AccidentRepository accidents;

    private MockHttpServletRequestBuilder report(int latitude) {
        return post("/api/accidents")
                .contentType("application/json")
                .content("""
                        {
                          "type": "COLLISION",
                          "severity": "SERIOUS",
                          "injured": false,
                          "latitude": %d,
                          "longitude": 79.84,
                          "description": "Two cars"
                        }
                        """.formatted(latitude));
    }

    private UsernamePasswordAuthenticationToken signedIn(User user) {
        return UsernamePasswordAuthenticationToken.authenticated(
                user, null, List.of());
    }

    @Test
    void savesReportForCitizen() throws Exception {

        User citizen = users.findByEmail("citizen@demo.com")
                .orElseThrow();

        mvc.perform(report(7)
                .with(authentication(signedIn(citizen))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.reporterId").doesNotExist());

        assertThat(accidents.findAll())
                .singleElement()
                .matches(accident -> accident.getReporterId().equals(citizen.getId()));
    }

    @Test
    void rejectsInvalidLatitude() throws Exception {

        User citizen = users.findByEmail("citizen@demo.com")
                .orElseThrow();

        mvc.perform(report(91)
                .with(authentication(signedIn(citizen))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isString());

        assertThat(accidents.count()).isZero();
    }

    @Test
    void requiresLogin() throws Exception {

        mvc.perform(report(7))
                .andExpect(status().isUnauthorized());

        assertThat(accidents.count()).isZero();
    }

    @Test
    void rejectsAdmin() throws Exception {

        User admin = users.findByEmail("admin@demo.com")
                .orElseThrow();

        mvc.perform(report(7)
                .with(authentication(signedIn(admin))))
                .andExpect(status().isForbidden());

        assertThat(accidents.count()).isZero();
    }
}