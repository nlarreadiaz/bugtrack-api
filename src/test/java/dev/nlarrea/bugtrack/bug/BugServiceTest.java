package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import dev.nlarrea.bugtrack.bug.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BugServiceTest {

    private static final CreateBugRequest REQUEST =
            new CreateBugRequest("Login fails", "Error 500 on submit", BugPriority.HIGH);

    @Mock
    private BugRepository bugRepository;

    @InjectMocks
    private BugService bugService;

    @Test
    void webReportsWaitForReview() {
        when(bugRepository.save(any(Bug.class))).thenAnswer(call -> call.getArgument(0));

        BugResponse response = bugService.createFromWeb(REQUEST);

        assertThat(response.title()).isEqualTo("Login fails");
        assertThat(response.description()).isEqualTo("Error 500 on submit");
        assertThat(response.priority()).isEqualTo(BugPriority.HIGH);
        assertThat(response.origin()).isEqualTo(BugOrigin.WEB);
        assertThat(response.status()).isEqualTo(BugStatus.PENDING_REVIEW);
    }

    @Test
    void storyTestAiBugsWaitForReview() {
        when(bugRepository.save(any(Bug.class))).thenAnswer(call -> call.getArgument(0));

        BugResponse response = bugService.createFromStoryTestAi(REQUEST);

        assertThat(response.origin()).isEqualTo(BugOrigin.STORYTEST_AI);
        assertThat(response.status()).isEqualTo(BugStatus.PENDING_REVIEW);
    }

    @Test
    void publicBoardAsksOnlyForPublicStatuses() {
        Bug bug = bugWithStatus(BugStatus.OPEN);
        when(bugRepository.findByStatusInOrderByCreatedAtDesc(
                Set.of(BugStatus.OPEN, BugStatus.IN_PROGRESS, BugStatus.RESOLVED)))
                .thenReturn(List.of(bug));

        assertThat(bugService.findPublicBoard()).containsExactly(BugResponse.from(bug));
    }

    @Test
    void searchReturnsRequestedPageNewestFirst() {
        Bug bug = bugWithStatus(BugStatus.OPEN);
        PageRequest secondPage = PageRequest.of(1, 5, Sort.by("createdAt", "id").descending());
        when(bugRepository.search(BugStatus.OPEN, null, BugOrigin.WEB, secondPage))
                .thenReturn(new PageImpl<>(List.of(bug), secondPage, 6));

        PageResponse<BugResponse> response = bugService.search(BugStatus.OPEN, null, BugOrigin.WEB, 1, 5);

        assertThat(response).isEqualTo(new PageResponse<>(List.of(BugResponse.from(bug)), 1, 5, 6, 2));
    }

    @Test
    void approvesPendingBug() {
        when(bugRepository.findById(1L)).thenReturn(Optional.of(bugWithStatus(BugStatus.PENDING_REVIEW)));

        BugResponse response = bugService.changeStatus(1L, BugStatus.OPEN);

        assertThat(response.status()).isEqualTo(BugStatus.OPEN);
    }

    @Test
    void rejectsForbiddenStatusChange() {
        Bug bug = bugWithStatus(BugStatus.PENDING_REVIEW);
        when(bugRepository.findById(1L)).thenReturn(Optional.of(bug));

        assertThatThrownBy(() -> bugService.changeStatus(1L, BugStatus.RESOLVED))
                .isInstanceOf(InvalidStatusChangeException.class)
                .hasMessage("Cannot change status from PENDING_REVIEW to RESOLVED");
        assertThat(bug.getStatus()).isEqualTo(BugStatus.PENDING_REVIEW);
    }

    @Test
    void failsWhenBugDoesNotExist() {
        when(bugRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bugService.changeStatus(99L, BugStatus.OPEN))
                .isInstanceOf(BugNotFoundException.class)
                .hasMessage("Bug 99 not found");
    }

    private static Bug bugWithStatus(BugStatus status) {
        return new Bug("Login fails", "Error 500 on submit", BugPriority.HIGH, BugOrigin.WEB, status);
    }
}
