package dev.nlarrea.bugtrack.bug.dto;

import dev.nlarrea.bugtrack.bug.BugStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull BugStatus status) {
}
