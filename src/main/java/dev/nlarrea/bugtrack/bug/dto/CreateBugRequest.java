package dev.nlarrea.bugtrack.bug.dto;

import dev.nlarrea.bugtrack.bug.BugPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateBugRequest(
        @Schema(example = "The export button does nothing")
        @NotBlank @Size(max = 150) @Pattern(regexp = NO_NULL_CHARACTER, message = NULL_CHARACTER_MESSAGE)
        String title,
        @Schema(example = "I click Export on the reports page and no file is downloaded.")
        @NotBlank @Size(max = 5000) @Pattern(regexp = NO_NULL_CHARACTER, message = NULL_CHARACTER_MESSAGE)
        String description,
        @NotNull BugPriority priority) {

    // PostgreSQL cannot store the null character in a text
    private static final String NO_NULL_CHARACTER = "[^\\x00]*";
    private static final String NULL_CHARACTER_MESSAGE = "must not contain null characters";
}
