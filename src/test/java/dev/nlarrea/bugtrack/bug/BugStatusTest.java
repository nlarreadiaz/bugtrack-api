package dev.nlarrea.bugtrack.bug;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class BugStatusTest {

    @ParameterizedTest
    @CsvSource({
            "PENDING_REVIEW, OPEN",
            "PENDING_REVIEW, REJECTED",
            "OPEN, IN_PROGRESS",
            "OPEN, REJECTED",
            "IN_PROGRESS, RESOLVED",
            "IN_PROGRESS, OPEN",
            "RESOLVED, OPEN"
    })
    void allowsValidChanges(BugStatus current, BugStatus target) {
        assertThat(current.canChangeTo(target)).isTrue();
    }

    @Test
    void allowsExactlySevenChanges() {
        long allowed = Arrays.stream(BugStatus.values())
                .flatMap(current -> Arrays.stream(BugStatus.values()).filter(current::canChangeTo))
                .count();

        assertThat(allowed).isEqualTo(7);
    }

    @ParameterizedTest
    @EnumSource(BugStatus.class)
    void neverAllowsLeavingRejected(BugStatus target) {
        assertThat(BugStatus.REJECTED.canChangeTo(target)).isFalse();
    }
}
