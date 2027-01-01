package dev.nlarrea.bugtrack.api;

import dev.nlarrea.bugtrack.bug.Bug;
import dev.nlarrea.bugtrack.bug.BugStatus;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static dev.nlarrea.bugtrack.bug.BugStatus.IN_PROGRESS;
import static dev.nlarrea.bugtrack.bug.BugStatus.OPEN;
import static dev.nlarrea.bugtrack.bug.BugStatus.PENDING_REVIEW;
import static dev.nlarrea.bugtrack.bug.BugStatus.REJECTED;
import static dev.nlarrea.bugtrack.bug.BugStatus.RESOLVED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class BugLifecycleApiTest extends ApiTest {

    // Written again here on purpose: if someone changes the rules in BugStatus, these tests fail
    private static final Map<BugStatus, Set<BugStatus>> ALLOWED_CHANGES = Map.of(
            PENDING_REVIEW, Set.of(OPEN, REJECTED),
            OPEN, Set.of(IN_PROGRESS, REJECTED),
            IN_PROGRESS, Set.of(RESOLVED, OPEN),
            RESOLVED, Set.of(OPEN),
            REJECTED, Set.of());

    @Test
    void visitorReportIsPublicOnlyAfterApproval() {
        int id = asVisitor()
                .body(bugJson("Login fails", "Error 500 on submit", "HIGH"))
                .post("/public/reports")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("title", equalTo("Login fails"))
                .body("origin", equalTo("WEB"))
                .body("status", equalTo("PENDING_REVIEW"))
                .extract().path("id");

        asVisitor().get("/public/board").then().statusCode(200).body("", empty());

        changeStatus((long) id, OPEN).then().statusCode(200).body("status", equalTo("OPEN"));

        asVisitor().get("/public/board").then().statusCode(200).body("id", contains(id));
    }

    @Test
    void storyTestAiBugIsSavedForReview() {
        asStoryTestAi()
                .body(bugJson("Cart total is wrong", "Discount applied twice", "CRITICAL"))
                .post("/bugs")
                .then().statusCode(201)
                .body("origin", equalTo("STORYTEST_AI"))
                .body("status", equalTo("PENDING_REVIEW"));

        assertThat(bugRepository.findAll()).singleElement()
                .satisfies(bug -> assertThat(bug.getTitle()).isEqualTo("Cart total is wrong"));
    }

    @Test
    void visitorCannotChooseStatusOrOrigin() {
        asVisitor()
                .body("""
                        {"title": "Hi", "description": "Text", "priority": "LOW",
                         "status": "RESOLVED", "origin": "STORYTEST_AI"}
                        """)
                .post("/public/reports")
                .then().statusCode(201)
                .body("status", equalTo("PENDING_REVIEW"))
                .body("origin", equalTo("WEB"));
    }

    @Test
    void boardHidesPendingAndRejectedBugs() {
        for (BugStatus status : BugStatus.values()) {
            saveBug(status);
        }

        asVisitor().get("/public/board")
                .then().statusCode(200)
                .body("status", containsInAnyOrder("OPEN", "IN_PROGRESS", "RESOLVED"));
    }

    // Every combination of the five statuses: 25 cases
    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("allStatusPairs")
    void appliesOnlyAllowedStatusChanges(BugStatus current, BugStatus target) {
        Bug bug = saveBug(current);

        if (ALLOWED_CHANGES.get(current).contains(target)) {
            changeStatus(bug.getId(), target).then().statusCode(200).body("status", equalTo(target.name()));
            assertThat(statusInDatabase(bug)).isEqualTo(target);
        } else {
            changeStatus(bug.getId(), target).then().statusCode(409)
                    .body("detail", equalTo("Cannot change status from " + current + " to " + target));
            assertThat(statusInDatabase(bug)).isEqualTo(current);
        }
    }

    @Test
    void statusChangeUpdatesOnlyTheUpdateDate() {
        Bug before = saveBug(OPEN);

        changeStatus(before.getId(), IN_PROGRESS).then().statusCode(200);

        Bug after = bugRepository.findById(before.getId()).orElseThrow();
        assertThat(after.getCreatedAt()).isEqualTo(before.getCreatedAt());
        assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
    }

    @Test
    void changingUnknownBugReturnsNotFound() {
        changeStatus(999_999L, OPEN).then().statusCode(404).body("detail", equalTo("Bug 999999 not found"));
    }

    private static Stream<Arguments> allStatusPairs() {
        return Arrays.stream(BugStatus.values())
                .flatMap(current -> Arrays.stream(BugStatus.values())
                        .map(target -> Arguments.of(current, target)));
    }

    private Response changeStatus(Long id, BugStatus status) {
        return asAdmin().body("{\"status\": \"" + status + "\"}").patch("/bugs/{id}", id);
    }

    private BugStatus statusInDatabase(Bug bug) {
        return bugRepository.findById(bug.getId()).orElseThrow().getStatus();
    }
}
