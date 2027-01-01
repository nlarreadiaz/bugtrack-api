package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import dev.nlarrea.bugtrack.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublicBugController.class)
@Import(SecurityConfig.class)
class PublicBugControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BugService bugService;

    @MockitoBean
    private ReportLimiter reportLimiter;

    @Test
    void acceptsValidReport() throws Exception {
        report("{\"title\":\"Login fails\",\"description\":\"Error 500\",\"priority\":\"HIGH\"}")
                .andExpect(status().isCreated());

        verify(bugService).createFromWeb(new CreateBugRequest("Login fails", "Error 500", BugPriority.HIGH));
    }

    @Test
    void acceptsTitleWithExactlyTheMaximumLength() throws Exception {
        report(bodyWithTitle("a".repeat(150))).andExpect(status().isCreated());
    }

    @Test
    void rejectsTitleOverTheMaximumLength() throws Exception {
        report(bodyWithTitle("a".repeat(151)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("size must be between 0 and 150"));

        verifyNoInteractions(bugService);
    }

    @Test
    void reportsEveryInvalidFieldAtOnce() throws Exception {
        report("{\"title\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").value("must not be blank"))
                .andExpect(jsonPath("$.errors.description").value("must not be blank"))
                .andExpect(jsonPath("$.errors.priority").value("must not be null"));

        verifyNoInteractions(bugService);
    }

    @Test
    void rejectsBrokenJson() throws Exception {
        report("{\"title\":")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is missing or is not valid JSON"));
    }

    @Test
    void stopsVisitorsWhoSendTooManyReports() throws Exception {
        doThrow(new TooManyReportsException(Duration.ofMinutes(10)))
                .when(reportLimiter).registerReport("127.0.0.1");

        report(bodyWithTitle("Login fails"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "600"))
                .andExpect(jsonPath("$.detail").value("Too many reports. Try again later"));

        verifyNoInteractions(bugService);
    }

    private static String bodyWithTitle(String title) {
        return "{\"title\":\"" + title + "\",\"description\":\"Error 500\",\"priority\":\"HIGH\"}";
    }

    private ResultActions report(String body) throws Exception {
        return mockMvc.perform(post("/public/reports").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
