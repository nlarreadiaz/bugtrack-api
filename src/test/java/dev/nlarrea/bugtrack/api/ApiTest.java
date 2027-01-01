package dev.nlarrea.bugtrack.api;

import dev.nlarrea.bugtrack.bug.Bug;
import dev.nlarrea.bugtrack.bug.BugOrigin;
import dev.nlarrea.bugtrack.bug.BugPriority;
import dev.nlarrea.bugtrack.bug.BugRepository;
import dev.nlarrea.bugtrack.bug.BugStatus;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import static io.restassured.RestAssured.given;

// Base of the API tests: the whole application, real HTTP and a real PostgreSQL
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfig.class)
abstract class ApiTest {

    protected static final String API_KEY = "test-api-key-with-at-least-32-characters";

    @LocalServerPort
    private int port;

    @Autowired
    protected BugRepository bugRepository;

    @BeforeEach
    void startWithEmptyDatabase() {
        RestAssured.port = port;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        bugRepository.deleteAll();
    }

    protected RequestSpecification asVisitor() {
        return given().contentType(ContentType.JSON);
    }

    protected RequestSpecification asStoryTestAi() {
        return asVisitor().header("X-API-Key", API_KEY);
    }

    protected RequestSpecification asAdmin() {
        String token = asVisitor()
                .body("""
                        {"username": "test-admin", "password": "test-password"}
                        """)
                .post("/auth/login")
                .then().statusCode(200)
                .extract().path("token");
        return asVisitor().auth().oauth2(token);
    }

    protected static String bugJson(String title, String description, String priority) {
        return """
                {"title": "%s", "description": "%s", "priority": "%s"}
                """.formatted(title, description, priority);
    }

    protected Bug saveBug(BugStatus status) {
        return saveBug(status, BugPriority.MEDIUM, BugOrigin.WEB);
    }

    protected Bug saveBug(BugStatus status, BugPriority priority, BugOrigin origin) {
        return bugRepository.save(new Bug("Login fails", "Error 500 on submit", priority, origin, status));
    }
}
