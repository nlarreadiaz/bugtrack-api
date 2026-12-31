package dev.nlarrea.bugtrack.bug;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(BugStatus current, BugStatus target) {
        super("Cannot change status from " + current + " to " + target);
    }
}
