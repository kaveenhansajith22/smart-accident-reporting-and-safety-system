package com.accident.system.security;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// Starts the real application (with a throw-away in-memory database, so your own data/ folder is untouched)
// and sends requests through the real security rules. The DataSeeder fills the demo accounts.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securityflowtest;DB_CLOSE_DELAY=-1")
class SecurityFlowTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        // addFilters puts Spring Security (and our JWT filter) in front of the controllers, as in the real app
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    // ----- helpers -----

    private MvcResult postJson(String url, String json, String token) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(json);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request).andReturn();
    }

    private MvcResult getWith(String url, String token) throws Exception {
        var request = get(url);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request).andReturn();
    }

    private int statusOf(MvcResult result) {
        return result.getResponse().getStatus();
    }

    private String bodyOf(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    private Map<?, ?> loginResponse(String email, String password) throws Exception {
        MvcResult result = postJson("/api/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}", null);
        assertEquals(200, statusOf(result), "login should work for " + email);
        return jsonMapper.readValue(bodyOf(result), Map.class);
    }

    private String loginToken(String email, String password) throws Exception {
        return (String) loginResponse(email, password).get("token");
    }

    private String uniqueEmail() {
        return "user" + System.nanoTime() + "@test.com";
    }

    private String registerJson(String email) {
        return "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"phone\":\"0771234567\",\"password\":\"secret123\"}";
    }

    // ----- tests -----

    @Test
    void registerThenLoginGivesACitizenToken() throws Exception {
        String email = uniqueEmail();

        MvcResult registered = postJson("/api/auth/register", registerJson(email), null);
        assertEquals(201, statusOf(registered));

        Map<?, ?> login = loginResponse(email, "secret123");
        assertEquals("CITIZEN", login.get("role"));
        assertNotNull(login.get("token"));
    }

    @Test
    void registeringTheSameEmailTwiceIsRefused() throws Exception {
        String email = uniqueEmail();
        assertEquals(201, statusOf(postJson("/api/auth/register", registerJson(email), null)));

        MvcResult second = postJson("/api/auth/register", registerJson(email), null);
        assertEquals(409, statusOf(second));
        assertTrue(bodyOf(second).contains("already registered"));
    }

    @Test
    void badRegistrationDataIsRefusedWithAMessage() throws Exception {
        MvcResult result = postJson("/api/auth/register", registerJson("not-an-email"), null);
        assertEquals(400, statusOf(result));
        assertTrue(bodyOf(result).contains("Email is not valid"));
    }

    @Test
    void wrongPasswordGives401() throws Exception {
        MvcResult result = postJson("/api/auth/login",
                "{\"email\":\"admin@demo.com\",\"password\":\"wrong\"}", null);
        assertEquals(401, statusOf(result));
        assertTrue(bodyOf(result).contains("Wrong email or password"));
    }

    @Test
    void meNeedsATokenAndShowsTheRole() throws Exception {
        MvcResult noToken = getWith("/api/auth/me", null);
        assertEquals(401, statusOf(noToken));
        assertTrue(bodyOf(noToken).contains("Please log in"));

        String token = loginToken("citizen@demo.com", "citizen123");
        MvcResult withToken = getWith("/api/auth/me", token);
        assertEquals(200, statusOf(withToken));
        assertTrue(bodyOf(withToken).contains("CITIZEN"));
    }

    @Test
    void aForgedTokenIsRefused() throws Exception {
        String token = loginToken("citizen@demo.com", "citizen123");
        MvcResult result = getWith("/api/auth/me", token + "x");   // the signature no longer matches
        assertEquals(401, statusOf(result));
    }

    @Test
    void aCitizenCannotUseAdminUrls() throws Exception {
        String token = loginToken("citizen@demo.com", "citizen123");
        MvcResult result = getWith("/api/admin/volunteers/pending", token);
        assertEquals(403, statusOf(result));
        assertTrue(bodyOf(result).contains("not allowed"));
    }

    @Test
    void anAdminCanUseAdminUrls() throws Exception {
        String token = loginToken("admin@demo.com", "admin123");
        MvcResult result = getWith("/api/admin/volunteers/pending", token);
        assertEquals(200, statusOf(result));
        assertTrue(bodyOf(result).contains("applicant@demo.com"));
    }

    @Test
    void aServiceUserHasAServiceIdButCannotReportOrAdminister() throws Exception {
        Map<?, ?> login = loginResponse("ambulance@demo.com", "service123");
        assertEquals("SERVICE", login.get("role"));
        assertNotNull(login.get("serviceId"));
        String token = (String) login.get("token");

        // reporting an accident is for citizens only
        assertEquals(403, statusOf(postJson("/api/accidents", "{}", token)));
        // admin URLs are for admins only
        assertEquals(403, statusOf(getWith("/api/admin/volunteers/pending", token)));
    }

    @Test
    void aCitizenCannotUseServiceUrls() throws Exception {
        String token = loginToken("citizen@demo.com", "citizen123");
        assertEquals(403, statusOf(getWith("/api/services/me/pending", token)));
    }

    @Test
    void publicUrlsNeedNoToken() throws Exception {
        // The map endpoint belongs to another member and may not exist yet (404).
        // What matters here: security does not block it.
        int status = statusOf(getWith("/api/accidents/active", null));
        assertNotEquals(401, status);
        assertNotEquals(403, status);
    }

    @Test
    void anAdminCreatesAServiceAndItCanLogIn() throws Exception {
        String adminToken = loginToken("admin@demo.com", "admin123");
        String email = uniqueEmail();

        MvcResult created = postJson("/api/admin/services",
                "{\"name\":\"Test Police\",\"email\":\"" + email + "\",\"password\":\"service123\","
                        + "\"phone\":\"0112345678\",\"type\":\"POLICE\",\"latitude\":7.2,\"longitude\":79.8}",
                adminToken);
        assertEquals(201, statusOf(created));

        Map<?, ?> login = loginResponse(email, "service123");
        assertEquals("SERVICE", login.get("role"));
        assertNotNull(login.get("serviceId"));
    }
}