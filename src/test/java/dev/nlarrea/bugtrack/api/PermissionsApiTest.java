package dev.nlarrea.bugtrack.api;

import dev.nlarrea.bugtrack.bug.BugStatus;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

class PermissionsApiTest extends ApiTest {

    @ParameterizedTest(name = "{0} {1}: visitor {2}, admin {3}, StoryTest AI {4}")
    @CsvSource({
            // method, path, visitor, admin, StoryTest AI
            "GET,   /public/board,   200, 200, 200",
            "POST,  /public/reports, 201, 201, 201",
            "GET,   /bugs,           401, 200, 403",
            "POST,  /bugs,           401, 403, 201",
            "PATCH, /bugs/{id},      401, 200, 403",
            "GET,   /bugs/{id},      401, 403, 403",
            "GET,   /unknown,        401, 403, 403"
    })
    void eachUserReachesOnlyTheirEndpoints(String method, String path, int visitor, int admin, int storyTestAi) {
        assertThat(call(asVisitor(), method, path)).as("visitor").isEqualTo(visitor);
        assertThat(call(asAdmin(), method, path)).as("admin").isEqualTo(admin);
        assertThat(call(asStoryTestAi(), method, path)).as("StoryTest AI").isEqualTo(storyTestAi);
    }

    @Test
    void rejectedRequestChangesNothing() {
        Long id = saveBug(BugStatus.PENDING_REVIEW).getId();

        asVisitor().body("{\"status\": \"OPEN\"}").patch("/bugs/{id}", id)
                .then().statusCode(401)
                .contentType("application/problem+json")
                .body("detail", equalTo("Valid credentials are required"));

        assertThat(bugRepository.findById(id).orElseThrow().getStatus()).isEqualTo(BugStatus.PENDING_REVIEW);
    }

    private int call(RequestSpecification user, String method, String path) {
        String url = path.replace("{id}", saveBug(BugStatus.PENDING_REVIEW).getId().toString());
        String body = method.equals("PATCH") ? "{\"status\": \"OPEN\"}" : bugJson("Title", "Text", "LOW");
        if (!method.equals("GET")) {
            user.body(body);
        }
        return user.request(method, url).statusCode();
    }
}
