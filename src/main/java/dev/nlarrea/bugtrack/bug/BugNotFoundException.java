package dev.nlarrea.bugtrack.bug;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class BugNotFoundException extends RuntimeException {

    public BugNotFoundException(Long id) {
        super("Bug " + id + " not found");
    }
}
