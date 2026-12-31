package dev.nlarrea.bugtrack.bug.dto;

import dev.nlarrea.bugtrack.bug.BugStatus;

public record ChangeStatusRequest(BugStatus status) {
}
