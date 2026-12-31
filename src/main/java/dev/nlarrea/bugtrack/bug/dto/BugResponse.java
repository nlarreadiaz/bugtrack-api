package dev.nlarrea.bugtrack.bug.dto;

import dev.nlarrea.bugtrack.bug.Bug;
import dev.nlarrea.bugtrack.bug.BugOrigin;
import dev.nlarrea.bugtrack.bug.BugPriority;
import dev.nlarrea.bugtrack.bug.BugStatus;

import java.time.Instant;

public record BugResponse(
        Long id,
        String title,
        String description,
        BugPriority priority,
        BugOrigin origin,
        BugStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static BugResponse from(Bug bug) {
        return new BugResponse(
                bug.getId(),
                bug.getTitle(),
                bug.getDescription(),
                bug.getPriority(),
                bug.getOrigin(),
                bug.getStatus(),
                bug.getCreatedAt(),
                bug.getUpdatedAt());
    }
}
