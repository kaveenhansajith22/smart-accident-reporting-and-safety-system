package com.accident.system.report;

import com.accident.system.entity.User;
import com.accident.system.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import com.accident.system.security.JwtService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;


import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.json.JsonCompareMode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:controller_test")
@AutoConfigureMockMvc
@Transactional
class ReportControllerTest {

        @Autowired JwtService jwt;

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

        private String bearer(User user) {
                return "Bearer " + jwt.createToken(user, null);
        }

        @Test
        void loginTokenCreatesAndTracksACitizensReport() throws Exception {
                var login = mvc.perform(post("/api/auth/login")
                                .contentType("application/json")
                                .content("""
                                        {"email":"citizen@demo.com","password":"citizen123"}
                                        """))
                        .andExpect(status().isOk())
                        .andReturn().getResponse();

                var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
                String token = "Bearer " + mapper.readTree(login.getContentAsString()).get("token").asText();
                var saved = mvc.perform(report(7).header("Authorization", token))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse();
                long id = mapper.readTree(saved.getContentAsString()).get("id").asLong();

                mvc.perform(get("/api/accidents/mine").header("Authorization", token))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[0].id").value(id));
        }

        @Test
        void limitsDescriptionBeforeSaving() throws Exception {
                User citizen = users.findByEmail("citizen@demo.com").orElseThrow();
                String json = """
                        {"type":"COLLISION","severity":"MINOR","injured":false,
                         "latitude":7,"longitude":79,"description":"%s"}
                        """;
                mvc.perform(report(7).content(json.formatted("x".repeat(1001)))
                                .header("Authorization", bearer(citizen)))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.message").value("Description must be 1000 characters or fewer"));
                mvc.perform(report(7).content(json.formatted("x".repeat(1000)))
                                .header("Authorization", bearer(citizen)))
                        .andExpect(status().isCreated());
        }

        @Test
        void malformedJsonHasReadableMessage() throws Exception {
                User citizen = users.findByEmail("citizen@demo.com").orElseThrow();
                mvc.perform(report(7).content("{").header("Authorization", bearer(citizen)))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.message").isNotEmpty());
        }

        @Test
        void savesReportForCitizen() throws Exception {

                User citizen = users.findByEmail("citizen@demo.com")
                                .orElseThrow();

                mvc.perform(report(7)
                                .header("Authorization", bearer(citizen)))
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
                                .header("Authorization", bearer(citizen)))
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
                                .header("Authorization", bearer(admin)))
                                .andExpect(status().isForbidden());

                assertThat(accidents.count()).isZero();
        }

        @Test
        void mineShowsOnlyMyReportsNewestFirst(
                        @Autowired JdbcTemplate db) throws Exception {

                User me = users.findByEmail("citizen@demo.com")
                                .orElseThrow();

                User other = users.findByEmail("volunteer@demo.com")
                                .orElseThrow();

                db.update("""
                                insert into accidents
                                (id, reporter_id, status, created_at,
                                 injured, latitude, longitude, confirmation_count)
                                values
                                (21, ?, 'RESOLVED', '2026-01-01 09:00:00',
                                 false, 7, 80, 1),

                                (20, ?, 'REPORTED', '2026-01-02 09:00:00',
                                 false, 7, 80, 1),

                                (22, ?, 'IN_PROGRESS', '2026-01-03 09:00:00',
                                 false, 7, 80, 1)
                                """,
                                me.getId(),
                                me.getId(),
                                other.getId());

                mvc.perform(get("/api/accidents/mine")
                                .param("reporterId", other.getId().toString())
                                .header("Authorization", bearer(me)))

                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.length()").value(2))
                                .andExpect(jsonPath("$[0].id").value(20))
                                .andExpect(jsonPath("$[1].id").value(21))
                                .andExpect(jsonPath("$[1].status")
                                                .value("RESOLVED"));
        }

        @Test
        void mineIsEmptyForANewCitizen() throws Exception {

                User me = users.findByEmail("citizen@demo.com")
                                .orElseThrow();

                mvc.perform(get("/api/accidents/mine")
                                .header("Authorization", bearer(me)))

                                .andExpect(status().isOk())
                                .andExpect(content().json(
                                                "[]",
                                                JsonCompareMode.STRICT));
        }

        @Test
        void mineRejectsAdmin() throws Exception {

                User admin = users.findByEmail("admin@demo.com")
                                .orElseThrow();

                mvc.perform(get("/api/accidents/mine")
                                .header("Authorization", bearer(admin)))

                                .andExpect(status().isForbidden());
        }

        @Test
        void mineRequiresLogin() throws Exception {

                mvc.perform(get("/api/accidents/mine"))
                                .andExpect(status().isUnauthorized());
        }

}