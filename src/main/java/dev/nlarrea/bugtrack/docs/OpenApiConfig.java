package dev.nlarrea.bugtrack.docs;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Describes the API for Swagger. It does not protect anything: that is the job of SecurityConfig
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "BugTrack API",
        version = "1.0.0",
        description = "Small Jira-like bug tracker. Errors use the Problem Details format (RFC 9457)."))
@SecurityScheme(
        name = OpenApiConfig.ADMIN_TOKEN,
        description = "Token returned by POST /auth/login",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
@SecurityScheme(
        name = OpenApiConfig.API_KEY,
        description = "Key of StoryTest AI",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = "X-API-Key")
public class OpenApiConfig {

    public static final String ADMIN_TOKEN = "adminToken";
    public static final String API_KEY = "storyTestApiKey";
}
