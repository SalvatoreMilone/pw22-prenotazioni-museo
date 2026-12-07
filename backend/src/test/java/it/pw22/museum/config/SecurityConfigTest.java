package it.pw22.museum.config;

import it.pw22.museum.controller.AuthController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Tests the real security filters without a database or mocked authentication. */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = SecurityConfigTest.TestConfig.class)
@TestPropertySource(properties = "pw22.admin.password=TestAdmin!2026")
class SecurityConfigTest {
    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, AuthController.class, ProbeController.class})
    static class TestConfig {}

    @RestController
    static class ProbeController {
        @GetMapping({"/api/visits", "/api/bookings", "/prenotazioni"})
        String read() { return "[]"; }
        @PostMapping("/api/bookings")
        @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
        void book() {}
        @DeleteMapping("/api/bookings/{reference}")
        @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
        void cancel() {}
    }

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filters;
    private MockMvc mvc;
    private final JsonMapper mapper = JsonMapper.builder().build();

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filters).build();
    }

    @Test
    void publicBookingRequiresCsrfAndRegisterRequiresAuthentication() throws Exception {
        assertEquals(200, mvc.perform(get("/api/visits")).andReturn().getResponse().getStatus());
        assertEquals(401, mvc.perform(get("/api/bookings")).andReturn().getResponse().getStatus());
        assertEquals(401, mvc.perform(get("/api/auth/session")).andReturn().getResponse().getStatus());
        var navigation = mvc.perform(get("/prenotazioni")).andReturn().getResponse();
        assertEquals(302, navigation.getStatus());
        assertEquals("/backoffice", navigation.getRedirectedUrl());
        assertEquals(403, mvc.perform(post("/api/bookings")).andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(post("/api/auth/login")).andReturn().getResponse().getStatus());
        MvcResult tokenResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        var session = (MockHttpSession) tokenResponse.getRequest().getSession(false);
        String token = token(tokenResponse);
        assertEquals(403, mvc.perform(post("/api/bookings").session(session)
                .header("X-CSRF-TOKEN", "wrong")).andReturn().getResponse().getStatus());
        assertEquals(201, mvc.perform(post("/api/bookings").session(session)
                .header("X-CSRF-TOKEN", token)).andReturn().getResponse().getStatus());
        assertEquals(401, mvc.perform(delete("/api/bookings/example").session(session)
                .header("X-CSRF-TOKEN", token)).andReturn().getResponse().getStatus());
    }

    @Test
    void loginRotatesSessionAndLogoutRevokesAccess() throws Exception {
        MvcResult tokenResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        var session = (MockHttpSession) tokenResponse.getRequest().getSession(false);
        String token = token(tokenResponse);
        String originalId = session.getId();
        assertEquals(401, mvc.perform(post("/api/auth/login").session(session)
                .header("X-CSRF-TOKEN", token).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin").param("password", "wrong")).andReturn().getResponse().getStatus());
        assertEquals(204, mvc.perform(post("/api/auth/login").session(session)
                .header("X-CSRF-TOKEN", token).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin").param("password", "TestAdmin!2026")
                .with(request -> {
                    request.setRequestedSessionId(session.getId());
                    request.setRequestedSessionIdValid(true);
                    return request;
                })).andReturn().getResponse().getStatus());
        assertNotEquals(originalId, session.getId());
        assertEquals(200, mvc.perform(get("/api/bookings").session(session)).andReturn().getResponse().getStatus());
        assertEquals(200, mvc.perform(get("/api/auth/session").session(session)).andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(delete("/api/bookings/example").session(session))
                .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(post("/api/auth/logout").session(session))
                .andReturn().getResponse().getStatus());
        String freshToken = token(mvc.perform(get("/api/auth/csrf").session(session)).andReturn());
        assertNotEquals(token, freshToken);
        assertEquals(204, mvc.perform(delete("/api/bookings/example").session(session)
                .header("X-CSRF-TOKEN", freshToken)).andReturn().getResponse().getStatus());
        assertEquals(204, mvc.perform(post("/api/auth/logout").session(session)
                .header("X-CSRF-TOKEN", freshToken)).andReturn().getResponse().getStatus());
        assertTrue(session.isInvalid());
        assertEquals(401, mvc.perform(get("/api/bookings")).andReturn().getResponse().getStatus());
    }

    private String token(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString()).path("token").stringValue();
    }
}
