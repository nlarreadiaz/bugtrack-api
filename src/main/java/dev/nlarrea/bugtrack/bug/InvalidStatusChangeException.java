package dev.nlarrea.bugtrack.bug;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(BugStatus current, BugStatus target) {
        super("Cannot change status from " + current + " to " + target);
    }
}
