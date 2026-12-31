package dev.nlarrea.bugtrack.bug.dto;

import dev.nlarrea.bugtrack.bug.BugPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBugRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 5000) String description,
        @NotNull BugPriority priority) {
}
