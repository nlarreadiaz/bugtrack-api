package dev.nlarrea.bugtrack.bug;

import java.time.Duration;

public class TooManyReportsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyReportsException(Duration retryAfter) {
        super("Too many reports. Try again later");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
