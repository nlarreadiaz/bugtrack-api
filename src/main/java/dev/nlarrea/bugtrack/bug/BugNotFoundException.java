package dev.nlarrea.bugtrack.bug;

public class BugNotFoundException extends RuntimeException {

    public BugNotFoundException(Long id) {
        super("Bug " + id + " not found");
    }
}
