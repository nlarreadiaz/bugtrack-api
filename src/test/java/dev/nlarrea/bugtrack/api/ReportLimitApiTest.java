package dev.nlarrea.bugtrack.api;

import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@TestPropertySource(properties = "bugtrack.reports.max-per-visitor=2")
class ReportLimitApiTest extends ApiTest {

    private int inventedIp;

    @Test
    void blocksTheReportAfterTheLimit() {
        report().statusCode(201);
        report().statusCode(201);
        report().statusCode(429)
                .contentType("application/problem+json")
                .header("Retry-After", notNullValue())
                .body("detail", equalTo("Too many reports. Try again later"));

        assertThat(bugRepository.count()).isEqualTo(2);
    }

    private ValidatableResponse report() {
        // A different invented IP each time: without configuration, the header must not avoid the limit
        return asVisitor().header("CF-Connecting-IP", "203.0.113." + ++inventedIp).body(bugJson("Title", "Text", "LOW")).post("/public/reports").then();
    }
}
