package dev.nlarrea.bugtrack.bug;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("bugtrack.reports")
public record ReportLimitProperties(int maxPerVisitor, Duration window, String visitorIpHeader) {
}
