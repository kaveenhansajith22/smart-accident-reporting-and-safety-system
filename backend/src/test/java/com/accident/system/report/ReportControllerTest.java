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
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.json.JsonCompareMode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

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
    @Sql(statements = {
            """
                    insert into accidents
                      (id, type, severity, latitude, longitude, status,
                       confirmation_count, injured, reporter_id,
                       description, photo_url)
                    values
                      (10,'FIRE','SERIOUS',7,80,'REPORTED',
                       1,true,42,'private','photo.jpg'),
                      (11,'COLLISION','MINOR',8,81,'IN_PROGRESS',
                       2,false,43,'private',null),
                      (12,'FIRE','MINOR',7,80,'RESOLVED',
                       1,false,42,null,null),
                      (13,'FIRE','MINOR',7,80,'FALSE_ALARM',
                       1,false,42,null,null);
                    """,
            """
                    insert into service_needs
                      (accident_id, service_type, status)
                    values
                      (11,'AMBULANCE','ARRIVED'),
                      (11,'POLICE','WAITING');
                    """,
            """
                    insert into accident_volunteers
                      (accident_id, volunteer_id, status)
                    values
                      (11,1,'ACCEPTED'),
                      (11,2,'ARRIVED'),
                      (11,3,'WITHDRAWN');
                    """
    })
    void publicMapShowsOnlyActiveReportsAndPublicFields()
            throws Exception {

        mvc.perform(get("/api/accidents/active"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {
                            "id": 11,
                            "type": "COLLISION",
                            "severity": "MINOR",
                            "latitude": 8,
                            "longitude": 81,
                            "status": "IN_PROGRESS",
                            "confirmationCount": 2,
                            "volunteersResponding": 2,
                            "needs": [
                              {
                                "serviceType": "AMBULANCE",
                                "status": "ARRIVED"
                              },
                              {
                                "serviceType": "POLICE",
                                "status": "WAITING"
                              }
                            ]
                          },
                          {
                            "id": 10,
                            "type": "FIRE",
                            "severity": "SERIOUS",
                            "latitude": 7,
                            "longitude": 80,
                            "status": "REPORTED",
                            "confirmationCount": 1,
                            "volunteersResponding": 0,
                            "needs": []
                          }
                        ]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void emptyMapReturnsAnEmptyList() throws Exception {

        mvc.perform(get("/api/accidents/active"))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        "[]",
                        JsonCompareMode.STRICT));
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