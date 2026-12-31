package dev.nlarrea.bugtrack.bug;

import dev.nlarrea.bugtrack.bug.dto.BugResponse;
import dev.nlarrea.bugtrack.bug.dto.CreateBugRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BugService {

    private static final Set<BugStatus> PUBLIC_STATUSES =
            Set.of(BugStatus.OPEN, BugStatus.IN_PROGRESS, BugStatus.RESOLVED);

    private final BugRepository bugRepository;

    public BugService(BugRepository bugRepository) {
        this.bugRepository = bugRepository;
    }

    @Transactional
    public BugResponse createFromWeb(CreateBugRequest request) {
        return create(request, BugOrigin.WEB, BugStatus.PENDING_REVIEW);
    }

    @Transactional
    public BugResponse createFromStoryTestAi(CreateBugRequest request) {
        return create(request, BugOrigin.STORYTEST_AI, BugStatus.PENDING_REVIEW);
    }

    public List<BugResponse> findAll() {
        return bugRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(BugResponse::from)
                .toList();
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
