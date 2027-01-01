package dev.nlarrea.bugtrack.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

class InvalidDataApiTest extends ApiTest {

    @ParameterizedTest
    @MethodSource("invalidBugs")
    void rejectsInvalidBugAndSavesNothing(String body, String invalidField) {
        asVisitor().body(body).post("/public/reports")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("detail", equalTo("Validation failed"))
                .body("errors", hasKey(invalidField));

        assertThat(bugRepository.count()).isZero();
    }

    private static Stream<Arguments> invalidBugs() {
        return Stream.of(
                argumentSet("empty title", bugJson("", "Text", "LOW"), "title"),
                argumentSet("blank title", bugJson("   ", "Text", "LOW"), "title"),
                argumentSet("title too long", bugJson("a".repeat(151), "Text", "LOW"), "title"),
                argumentSet("null character in title", bugJson("a\\u0000b", "Text", "LOW"), "title"),
                argumentSet("empty description", bugJson("Title", "", "LOW"), "description"),
                argumentSet("description too long", bugJson("Title", "a".repeat(5001), "LOW"), "description"),
                argumentSet("null character in description", bugJson("Title", "a\\u0000b", "LOW"), "description"),
                argumentSet("unknown priority", bugJson("Title", "Text", "URGENT"), "priority"),
                argumentSet("priority as a number",
                        "{\"title\": \"Title\", \"description\": \"Text\", \"priority\": 0}", "priority"),
                argumentSet("missing priority", "{\"title\": \"Title\", \"description\": \"Text\"}", "priority"));
    }

    @Test
    void savesTextsOfMaximumLengthAndSpecialCharacters() {
        String title = "ñ€😀'; DROP TABLE bugs; --";
        String description = "a".repeat(5000);

        asVisitor().body(bugJson(title, description, "LOW")).post("/public/reports").then().statusCode(201);
        asVisitor().body(bugJson("a".repeat(150), "Text", "LOW")).post("/public/reports").then().statusCode(201);

        assertThat(bugRepository.findAll())
                .extracting(bug -> bug.getTitle().length() == 150 ? "maximum" : bug.getTitle())
                .containsExactlyInAnyOrder("maximum", title);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "\"text\""})
    void rejectsBodyThatIsNotABug(String body) {
        asVisitor().body(body).post("/public/reports")
                .then().statusCode(400)
                .body("detail", equalTo("Request body is missing or is not valid JSON"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "page=1000001", "size=0", "size=101", "page=abc", "status=FOO", "priority=FOO", "origin=FOO"})
    void rejectsInvalidSearch(String query) {
        asAdmin().get("/bugs?" + query)
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void acceptsTheLastAllowedPage() {
        asAdmin().get("/bugs?page=1000000&size=100").then().statusCode(200);
    }

    @Test
    void rejectsBodyThatIsNotJson() {
        asVisitor().contentType("text/plain").body("hello").post("/public/reports")
                .then().statusCode(415)
                .contentType("application/problem+json");
    }
}
