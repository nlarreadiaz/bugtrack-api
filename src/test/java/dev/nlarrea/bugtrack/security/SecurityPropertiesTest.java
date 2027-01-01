package dev.nlarrea.bugtrack.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityPropertiesTest {

    private final ApplicationContextRunner application = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class)
            .withPropertyValues(
                    "bugtrack.security.admin-username=admin",
                    "bugtrack.security.admin-password=password",
                    "bugtrack.security.jwt-secret=" + "a".repeat(32),
                    "bugtrack.security.jwt-duration=1h",
                    "bugtrack.security.storytest-api-key=" + "b".repeat(32),
                    "bugtrack.security.web-origin=https://nlarrea.dev");

    @Test
    void startsWithValidValues() {
        application.run(context -> assertThat(context).hasNotFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "admin-username=",
            "admin-password=",
            "jwt-secret=",
            "jwt-secret=only-31-characters-is-not-enoug",
            "storytest-api-key=",
            "storytest-api-key=short",
            "web-origin="
    })
    void refusesToStartWithMissingOrWeakSecrets(String property) {
        application.withPropertyValues("bugtrack.security." + property)
                .run(context -> assertThat(context).hasFailed());
    }

    @EnableConfigurationProperties(SecurityProperties.class)
    static class TestConfig {
    }
}
