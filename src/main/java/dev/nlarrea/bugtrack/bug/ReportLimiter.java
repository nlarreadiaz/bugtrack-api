package dev.nlarrea.bugtrack.bug;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Counts reports per visitor in memory: enough for one instance of the API
@Component
public class ReportLimiter {

    private final Map<String, Visits> visitsByVisitor = new ConcurrentHashMap<>();
    private final ReportLimitProperties properties;
    private final Clock clock;

    public ReportLimiter(ReportLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void registerReport(String visitor) {
        Instant now = clock.instant();
        // Forget old visitors, so the map does not grow forever
        visitsByVisitor.values().removeIf(visits -> !now.isBefore(visits.resetAt()));

        // merge is atomic: two requests at the same time are both counted
        Visits visits = visitsByVisitor.merge(
                visitor,
                new Visits(1, now.plus(properties.window())),
                (current, first) -> new Visits(current.count() + 1, current.resetAt()));

        if (visits.count() > properties.maxPerVisitor()) {
            throw new TooManyReportsException(Duration.between(now, visits.resetAt()));
        }
    }

    private record Visits(int count, Instant resetAt) {
    }
}
