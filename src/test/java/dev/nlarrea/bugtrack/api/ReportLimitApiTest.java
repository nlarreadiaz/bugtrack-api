package dev.nlarrea.bugtrack.api;

import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@TestPropertySource(properties = "bugtrack.reports.max-per-visitor=2")
class ReportLimitApiTest extends ApiTest {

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
        return asVisitor().body(bugJson("Title", "Text", "LOW")).post("/public/reports").then();
    }
}
