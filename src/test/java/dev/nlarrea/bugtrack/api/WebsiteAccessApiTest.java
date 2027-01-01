package dev.nlarrea.bugtrack.api;

import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

// What a browser asks before it lets the JavaScript of a page call the API (CORS)
class WebsiteAccessApiTest extends ApiTest {

    private static final String WEBSITE = "https://nlarrea.dev";
    private static final String ALLOWED_ORIGIN = "Access-Control-Allow-Origin";

    @Test
    void theWebsiteCanReadTheBoard() {
        asVisitor().header("Origin", WEBSITE).get("/public/board")
                .then().statusCode(200)
                .header(ALLOWED_ORIGIN, equalTo(WEBSITE));
    }

    @Test
    void theWebsiteCanSendReports() {
        preflight(WEBSITE, "POST", "/public/reports")
                .statusCode(200)
                .header(ALLOWED_ORIGIN, equalTo(WEBSITE))
                .header("Access-Control-Allow-Methods", containsString("POST"));

        asVisitor().header("Origin", WEBSITE).body(bugJson("Title", "Text", "LOW")).post("/public/reports")
                .then().statusCode(201)
                .header(ALLOWED_ORIGIN, equalTo(WEBSITE));
    }

    // Without this header in the error, the page could not read why the report failed
    @Test
    void theWebsiteCanReadErrors() {
        asVisitor().header("Origin", WEBSITE).body(bugJson("", "Text", "LOW")).post("/public/reports")
                .then().statusCode(400)
                .header(ALLOWED_ORIGIN, equalTo(WEBSITE));
    }

    @Test
    void otherWebsitesCannotUseThePublicRoutes() {
        preflight("https://example.com", "POST", "/public/reports")
                .statusCode(403)
                .header(ALLOWED_ORIGIN, nullValue());
    }

    // The browser blocks the call because this header is missing, whatever the status is
    @Test
    void noWebsiteCanUseTheAdministratorRoutes() {
        preflight(WEBSITE, "GET", "/bugs")
                .header(ALLOWED_ORIGIN, nullValue());
    }

    private ValidatableResponse preflight(String origin, String method, String path) {
        return asVisitor()
                .header("Origin", origin)
                .header("Access-Control-Request-Method", method)
                .header("Access-Control-Request-Headers", "content-type")
                .options(path)
                .then();
    }
}
