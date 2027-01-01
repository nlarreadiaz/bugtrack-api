package dev.nlarrea.bugtrack.bug;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportLimiterTest {

    private static final Instant START = Instant.parse("2027-01-01T10:00:00Z");

    @Mock
    private Clock clock;

    private ReportLimiter limiter;

    @BeforeEach
    void allowTwoReportsPerHour() {
        limiter = new ReportLimiter(new ReportLimitProperties(2, Duration.ofHours(1), ""), clock);
        when(clock.instant()).thenReturn(START);
        limiter.registerReport("visitor");
        limiter.registerReport("visitor");
    }

    @Test
    void blocksReportsOverTheLimit() {
        when(clock.instant()).thenReturn(START.plus(Duration.ofMinutes(50)));

        assertThatThrownBy(() -> limiter.registerReport("visitor"))
                .isInstanceOfSatisfying(TooManyReportsException.class, exception ->
                        assertThat(exception.getRetryAfter())
                                .isEqualTo(Duration.ofMinutes(10)));
    }

    @Test
    void countsEachVisitorSeparately() {
        assertThatCode(() -> limiter.registerReport("another visitor")).doesNotThrowAnyException();
    }

    @Test
    void allowsReportsAgainWhenTheWindowEnds() {
        when(clock.instant()).thenReturn(START.plus(Duration.ofHours(1)));

        assertThatCode(() -> limiter.registerReport("visitor")).doesNotThrowAnyException();
    }
}
