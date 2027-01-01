package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import dev.nlarrea.bugtrack.bug.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BugService {

    private static final Set<BugStatus> PUBLIC_STATUSES =
            Set.of(BugStatus.OPEN, BugStatus.IN_PROGRESS, BugStatus.RESOLVED);

    // The id breaks ties, so a bug never appears on two pages
    private static final Sort NEWEST_FIRST = Sort.by("createdAt", "id").descending();

    private final BugRepository bugRepository;

    public BugService(BugRepository bugRepository) {
        this.bugRepository = bugRepository;
    }

    @Transactional
    public BugResponse createFromWeb(CreateBugRequest request) {
        return create(request, BugOrigin.WEB, BugStatus.PENDING_REVIEW);
    }

    @Transactional
    // StoryTest AI is trusted, so its bugs skip the review. The administrator can still reject them
    public BugResponse createFromStoryTestAi(CreateBugRequest request) {
        return create(request, BugOrigin.STORYTEST_AI, BugStatus.OPEN);
    }

    public PageResponse<BugResponse> search(
            BugStatus status, BugPriority priority, BugOrigin origin, int page, int size) {
        Page<Bug> bugs = bugRepository.search(
                status, priority, origin, PageRequest.of(page, size, NEWEST_FIRST));
        return PageResponse.from(bugs.map(BugResponse::from));
    }

    public List<BugResponse> findPublicBoard() {
        return bugRepository.findByStatusInOrderByCreatedAtDesc(PUBLIC_STATUSES).stream()
                .map(BugResponse::from)
                .toList();
    }

    @Transactional
    public BugResponse changeStatus(Long id, BugStatus newStatus) {
        Bug bug = bugRepository.findById(id).orElseThrow(() -> new BugNotFoundException(id));
        bug.changeStatus(newStatus);
        return BugResponse.from(bug);
    }

    private BugResponse create(CreateBugRequest request, BugOrigin origin, BugStatus status) {
        Bug bug = new Bug(request.title(), request.description(), request.priority(), origin, status);
        return BugResponse.from(bugRepository.save(bug));
    }
}
