package com.accident.system.report;

import com.accident.system.dispatch.NotificationRepository;
import com.accident.system.dispatch.ServiceNeedRepository;
import com.accident.system.entity.Notification;
import com.accident.system.realtime.AlertService;
import com.accident.system.repository.UserRepository;
import com.accident.system.security.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:report_integration")
@AutoConfigureMockMvc
class ReportingIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired AccidentRepository accidents;
    @Autowired ServiceNeedRepository needs;
    @Autowired NotificationRepository notifications;
    @Autowired JwtService jwt;
    @Autowired JsonMapper mapper;
    @Autowired TransactionTemplate transactions;

    // Exercise all business services. Replace only the final socket/SMS transport.
    @MockitoBean AlertService alerts;

    private MockHttpServletRequestBuilder report(String email, double latitude) {
        var user = users.findByEmail(email).orElseThrow();
        return post("/api/accidents")
                .header("Authorization", "Bearer " + jwt.createToken(user, null))
                .contentType("application/json")
                .content("""
                        {"latitude":%s,"longitude":79.84,"type":"COLLISION","severity":"SERIOUS",
                         "injured":true,"description":"Private description"}
                        """.formatted(latitude));
    }

    @Test
    void oneReportDispatchesAndWarnsWithoutRepeatingAnyAlerts() throws Exception {
        var result = mvc.perform(report("citizen@demo.com", 7.2100))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.servicesAlerted.AMBULANCE").value(1))
                .andExpect(jsonPath("$.servicesAlerted.POLICE").value(1))
                .andExpect(jsonPath("$.servicesAlerted.FIRE").doesNotExist())
                .andExpect(jsonPath("$.firstAid.steps[0]").isNotEmpty())
                .andExpect(jsonPath("$.firstAid.disclaimer").isNotEmpty())
                .andReturn().getResponse();
        long id = mapper.readTree(result.getContentAsString()).get("id").asLong();
        assertThat(needs.findByAccidentId(id)).hasSize(2);
        assertThat(notifications.findByAccidentId(id)).hasSize(2)
                .allMatch(n -> n.getChannel() == Notification.Channel.SMS);
        verify(alerts, times(2)).alertService(anyLong(), any());
        verify(alerts).alertVolunteer(anyLong(), any());
        var payload = ArgumentCaptor.forClass(Object.class);
        verify(alerts).alertPublic(payload.capture());
        var event = (Map<?, ?>) payload.getValue();
        assertThat(event.get("event")).isEqualTo("new_accident");
        assertThat(event.get("id")).isEqualTo(id);
        assertThat(event.keySet().stream().map(Object::toString).toList()).containsExactlyInAnyOrder(
                "event", "id", "type", "severity", "latitude", "longitude", "status",
                "confirmationCount", "needs", "volunteersResponding");

        clearInvocations(alerts);
        mvc.perform(report("volunteer@demo.com", 7.2100))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.accidentId").value(id));
        verifyNoInteractions(alerts);
        assertThat(needs.findByAccidentId(id)).hasSize(2);
    }

    @Test
    void volunteerReportingTheirOwnAccidentIsExcluded() throws Exception {
        when(alerts.isServiceOnline(anyLong())).thenReturn(true);
        var result = mvc.perform(report("volunteer@demo.com", 7.2130))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = mapper.readTree(result.getContentAsString()).get("id").asLong();
        verify(alerts, never()).alertVolunteer(anyLong(), any());
        assertThat(notifications.findByAccidentId(id)).hasSize(2)
                .allMatch(n -> n.getChannel() == Notification.Channel.WEBSOCKET);
    }

    @Test
    void rollbackDiscardsReportNeedsAndQueuedAlerts() {
        long before = accidents.count();
        long beforeNeeds = needs.count();
        long beforeNotifications = notifications.count();
        transactions.executeWithoutResult(tx -> {
            try {
                mvc.perform(report("citizen@demo.com", 7.2160)).andExpect(status().isCreated());
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
            assertThat(needs.count()).isEqualTo(beforeNeeds + 2);
            tx.setRollbackOnly();
        });
        assertThat(accidents.count()).isEqualTo(before);
        assertThat(needs.count()).isEqualTo(beforeNeeds);
        assertThat(notifications.count()).isEqualTo(beforeNotifications);
        verify(alerts, never()).alertVolunteer(anyLong(), any());
        verify(alerts, never()).alertPublic(any());
        verify(alerts, never()).alertService(anyLong(), any());
    }
}
