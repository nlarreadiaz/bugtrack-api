package dev.nlarrea.bugtrack.bug;

public enum BugStatus {
    PENDING_REVIEW,
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    REJECTED;

    public boolean canChangeTo(BugStatus target) {
        return switch (this) {
            case PENDING_REVIEW -> target == OPEN || target == REJECTED;
            case OPEN -> target == IN_PROGRESS || target == REJECTED;
            case IN_PROGRESS -> target == RESOLVED || target == OPEN;
            case RESOLVED -> target == OPEN;
            case REJECTED -> false;
        };
    }
}
