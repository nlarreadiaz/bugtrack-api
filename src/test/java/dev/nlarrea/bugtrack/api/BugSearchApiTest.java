package dev.nlarrea.bugtrack.api;

import dev.nlarrea.bugtrack.bug.BugOrigin;
import dev.nlarrea.bugtrack.bug.BugPriority;
import dev.nlarrea.bugtrack.bug.BugStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;

class BugSearchApiTest extends ApiTest {

    @ParameterizedTest(name = "[{0}] finds {1}")
    @CsvSource({
            "page=0, 4",
            "status=OPEN, 2",
            "priority=HIGH, 2",
            "origin=WEB, 3",
            "status=OPEN&priority=HIGH, 1",
            "status=OPEN&priority=HIGH&origin=WEB, 1",
            "status=OPEN&priority=HIGH&origin=STORYTEST_AI, 0"
    })
    void combinesFilters(String query, int expected) {
        saveBug(BugStatus.OPEN, BugPriority.HIGH, BugOrigin.WEB);
        saveBug(BugStatus.OPEN, BugPriority.LOW, BugOrigin.WEB);
        saveBug(BugStatus.PENDING_REVIEW, BugPriority.HIGH, BugOrigin.STORYTEST_AI);
        saveBug(BugStatus.REJECTED, BugPriority.LOW, BugOrigin.WEB);

        asAdmin().get("/bugs?" + query)
                .then().statusCode(200)
                .body("totalElements", equalTo(expected))
                .body("content.size()", equalTo(expected));
    }

    @Test
    void pagesShowEveryBugOnceNewestFirst() {
        List<Integer> newestFirst = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            newestFirst.addFirst(saveBug(BugStatus.OPEN).getId().intValue());
        }

        List<Integer> seen = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            seen.addAll(asAdmin().get("/bugs?size=2&page=" + page)
                    .then().statusCode(200)
                    .body("page", equalTo(page))
                    .body("size", equalTo(2))
                    .body("totalElements", equalTo(5))
                    .body("totalPages", equalTo(3))
                    .extract().path("content.id"));
        }

        assertThat(seen).isEqualTo(newestFirst);
    }

    @Test
    void pageAfterTheLastOneIsEmpty() {
        saveBug(BugStatus.OPEN);

        asAdmin().get("/bugs?page=7")
                .then().statusCode(200)
                .body("content", empty())
                .body("totalElements", equalTo(1));
    }
}
