package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.PageResponse;
import dev.nlarrea.bugtrack.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BugController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class BugControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BugService bugService;

    @Test
    void usesDefaultPageAndNoFilters() throws Exception {
        when(bugService.search(null, null, null, 0, 20))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/bugs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void passesFiltersToTheService() throws Exception {
        mockMvc.perform(get("/bugs?status=OPEN&priority=HIGH&origin=WEB&page=2&size=5"))
                .andExpect(status().isOk());

        verify(bugService).search(BugStatus.OPEN, BugPriority.HIGH, BugOrigin.WEB, 2, 5);
    }

    @ParameterizedTest
    @CsvSource({"page, -1", "size, 0", "size, 101"})
    void rejectsInvalidPagination(String parameter, String value) throws Exception {
        mockMvc.perform(get("/bugs").param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors." + parameter).exists());

        verifyNoInteractions(bugService);
    }

    @Test
    void rejectsUnknownFilterValue() throws Exception {
        mockMvc.perform(get("/bugs?status=FOO"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void explainsForbiddenStatusChange() throws Exception {
        when(bugService.changeStatus(1L, BugStatus.RESOLVED))
                .thenThrow(new InvalidStatusChangeException(BugStatus.OPEN, BugStatus.RESOLVED));

        changeStatus(1, "{\"status\":\"RESOLVED\"}")
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Cannot change status from OPEN to RESOLVED"));
    }

    @Test
    void returnsNotFoundForUnknownBug() throws Exception {
        when(bugService.changeStatus(99L, BugStatus.OPEN)).thenThrow(new BugNotFoundException(99L));

        changeStatus(99, "{\"status\":\"OPEN\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Bug 99 not found"));
    }

    @Test
    void requiresStatus() throws Exception {
        changeStatus(1, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").value("must not be null"));
    }

    @Test
    void listsAllowedValuesForUnknownStatus() throws Exception {
        changeStatus(1, "{\"status\":\"FOO\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").value(
                        "must be one of [PENDING_REVIEW, OPEN, IN_PROGRESS, RESOLVED, REJECTED]"));
    }

    @Test
    void hidesDetailsOfUnexpectedErrors() throws Exception {
        when(bugService.changeStatus(1L, BugStatus.OPEN)).thenThrow(new IllegalStateException("secret detail"));

        changeStatus(1, "{\"status\":\"OPEN\"}")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Unexpected error"));
    }

    private ResultActions changeStatus(long id, String body) throws Exception {
        return mockMvc.perform(patch("/bugs/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
