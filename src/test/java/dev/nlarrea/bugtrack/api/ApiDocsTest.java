package dev.nlarrea.bugtrack.api;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;

class ApiDocsTest extends ApiTest {

    @Test
    void documentsEveryEndpointAndItsCredentials() {
        asVisitor().get("/v3/api-docs")
                .then().statusCode(200)
                .body("paths.keySet()", containsInAnyOrder(
                        "/auth/login", "/public/reports", "/public/board", "/bugs", "/bugs/{id}"))
                .body("paths.'/bugs'.get.security[0]", hasKey("adminToken"))
                .body("paths.'/bugs'.post.security[0]", hasKey("storyTestApiKey"))
                .body("paths.'/bugs/{id}'.patch.security[0]", hasKey("adminToken"))
                .body("paths.'/public/board'.get.security", nullValue());
    }

    @Test
    void anyoneCanOpenSwagger() {
        asVisitor().get("/swagger-ui.html")
                .then().statusCode(200)
                .body(containsString("Swagger UI"));
    }
}
