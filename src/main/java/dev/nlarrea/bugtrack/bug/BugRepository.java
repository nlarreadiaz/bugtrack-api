package dev.nlarrea.bugtrack.bug;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface BugRepository extends JpaRepository<Bug, Long> {

    // A null filter means "do not filter by this field"
    @Query("""
            SELECT b FROM Bug b
            WHERE (:status IS NULL OR b.status = :status)
              AND (:priority IS NULL OR b.priority = :priority)
              AND (:origin IS NULL OR b.origin = :origin)
            """)
    Page<Bug> search(BugStatus status, BugPriority priority, BugOrigin origin, Pageable pageable);

    List<Bug> findByStatusInOrderByCreatedAtDesc(Collection<BugStatus> statuses);
}
