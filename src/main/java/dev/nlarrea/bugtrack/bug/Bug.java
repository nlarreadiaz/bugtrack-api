package dev.nlarrea.bugtrack.bug;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "bugs")
public class Bug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 5000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BugPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BugOrigin origin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BugStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    // Required by JPA
    protected Bug() {
    }

    public Bug(String title, String description, BugPriority priority, BugOrigin origin, BugStatus status) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.origin = origin;
        this.status = status;
        this.createdAt = now();
        this.updatedAt = this.createdAt;
    }

    public void changeStatus(BugStatus newStatus) {
        if (!status.canChangeTo(newStatus)) {
            throw new InvalidStatusChangeException(status, newStatus);
        }
        this.status = newStatus;
        this.updatedAt = now();
    }

    // PostgreSQL stores microseconds, so we drop the nanoseconds Java may add
    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public BugPriority getPriority() {
        return priority;
    }

    public BugOrigin getOrigin() {
        return origin;
    }

    public BugStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
