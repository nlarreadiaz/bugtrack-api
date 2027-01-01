package dev.nlarrea.bugtrack.api;

import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

// Behind a proxy all the requests come from the same IP, and the header tells the visitors apart
@TestPropertySource(properties = {
        "bugtrack.reports.max-per-visitor=1",
        "bugtrack.reports.visitor-ip-header=CF-Connecting-IP"})
class VisitorIpApiTest extends ApiTest {

    @Test
    void countsTheReportsOfEachVisitorSeparately() {
        reportFrom("203.0.113.1").statusCode(201);
        reportFrom("203.0.113.1").statusCode(429);
        reportFrom("203.0.113.2").statusCode(201);
    }

    private ValidatableResponse reportFrom(String ip) {
        return asVisitor().header("CF-Connecting-IP", ip)
                .body(bugJson("Title", "Text", "LOW"))
                .post("/public/reports").then();
    }
}
