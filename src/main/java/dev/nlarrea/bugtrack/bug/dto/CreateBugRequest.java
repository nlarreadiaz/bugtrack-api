package dev.nlarrea.bugtrack.bug.dto;

import dev.nlarrea.bugtrack.bug.BugPriority;

public record CreateBugRequest(String title, String description, BugPriority priority) {
}
