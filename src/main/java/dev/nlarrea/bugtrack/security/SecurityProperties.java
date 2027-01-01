package dev.nlarrea.bugtrack.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

// The application does not start if any of these values is missing or too short
@Validated
@ConfigurationProperties("bugtrack.security")
public record SecurityProperties(
        @NotBlank String adminUsername,
        @NotBlank String adminPassword,
        @NotNull @Size(min = 32) String jwtSecret,
        @NotNull Duration jwtDuration,
        @NotNull @Size(min = 32) String storytestApiKey,
        @NotBlank String webOrigin) {
}
