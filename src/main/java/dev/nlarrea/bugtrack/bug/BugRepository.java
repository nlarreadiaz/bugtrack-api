package dev.nlarrea.bugtrack.bug;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface BugRepository extends JpaRepository<Bug, Long> {

    List<Bug> findAllByOrderByCreatedAtDesc();

    List<Bug> findByStatusInOrderByCreatedAtDesc(Collection<BugStatus> statuses);
}
