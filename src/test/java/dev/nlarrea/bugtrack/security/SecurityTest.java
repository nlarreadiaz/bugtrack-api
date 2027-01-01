package dev.nlarrea.bugtrack.security;

import com.jayway.jsonpath.JsonPath;
import dev.nlarrea.bugtrack.bug.BugController;
import dev.nlarrea.bugtrack.bug.BugService;
import dev.nlarrea.bugtrack.bug.PublicBugController;
import dev.nlarrea.bugtrack.bug.ReportLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, BugController.class, PublicBugController.class})
@Import({SecurityConfig.class, AuthService.class})
class SecurityTest {

    private static final String API_KEY = "test-api-key-with-at-least-32-characters";
    private static final String BUG = "{\"title\":\"Login fails\",\"description\":\"Error 500\",\"priority\":\"HIGH\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BugService bugService;

    @MockitoBean
    private ReportLimiter reportLimiter;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void useCurrentTime() {
        when(clock.instant()).thenReturn(Instant.now());
    }

    @Test
    void adminCanListAndUpdateBugs() throws Exception {
        String token = loginAsAdmin();

        mockMvc.perform(withToken(get("/bugs"), token)).andExpect(status().isOk());
        mockMvc.perform(withToken(changeStatus(), token)).andExpect(status().isOk());
    }

    @Test
    void adminCannotCreateBugsAsStoryTestAi() throws Exception {
        mockMvc.perform(withToken(createBug(), loginAsAdmin()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("You do not have permission to do this"));
    }

    @Test
    void storyTestAiCanOnlyCreateBugs() throws Exception {
        mockMvc.perform(createBug().header(ApiKeyFilter.HEADER, API_KEY)).andExpect(status().isCreated());
        mockMvc.perform(get("/bugs").header(ApiKeyFilter.HEADER, API_KEY)).andExpect(status().isForbidden());
        mockMvc.perform(changeStatus().header(ApiKeyFilter.HEADER, API_KEY)).andExpect(status().isForbidden());
    }

    @Test
    void visitorsCanOnlyUsePublicEndpoints() throws Exception {
        mockMvc.perform(get("/public/board")).andExpect(status().isOk());
        mockMvc.perform(post("/public/reports").contentType(MediaType.APPLICATION_JSON).content(BUG))
                .andExpect(status().isCreated());
        expectUnauthorized(mockMvc.perform(get("/bugs")));
        expectUnauthorized(mockMvc.perform(changeStatus()));
        expectUnauthorized(mockMvc.perform(createBug()));
    }

    @Test
    void rejectsWrongApiKey() throws Exception {
        expectUnauthorized(mockMvc.perform(createBug().header(ApiKeyFilter.HEADER, "wrong-key")));
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        when(clock.instant()).thenReturn(Instant.now().minus(Duration.ofHours(2)));
        String expiredToken = loginAsAdmin();

        expectUnauthorized(mockMvc.perform(withToken(get("/bugs"), expiredToken)));
    }

    @Test
    void rejectsTokenWithChangedContent() throws Exception {
        String[] parts = loginAsAdmin().split("\\.");
        String changedToken = parts[0] + "." + parts[1] + "x." + parts[2];

        expectUnauthorized(mockMvc.perform(withToken(get("/bugs"), changedToken)));
    }

    @ParameterizedTest
    @CsvSource({"test-admin, wrong-password", "unknown-user, test-password"})
    void loginFailsWithTheSameMessageForUserAndPassword(String username, String password) throws Exception {
        login(username, password)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    private static void expectUnauthorized(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Valid credentials are required"));
    }

    private String loginAsAdmin() throws Exception {
        String body = login("test-admin", "test-password")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private static MockHttpServletRequestBuilder createBug() {
        return post("/bugs").contentType(MediaType.APPLICATION_JSON).content(BUG);
    }

    private static MockHttpServletRequestBuilder changeStatus() {
        return patch("/bugs/1").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"OPEN\"}");
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
}
