package dev.nlarrea.bugtrack;

import dev.nlarrea.bugtrack.bug.ReportLimitProperties;
import dev.nlarrea.bugtrack.security.SecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@SpringBootApplication
@EnableConfigurationProperties({SecurityProperties.class, ReportLimitProperties.class})
public class BugtrackApplication {

    public static void main(String[] args) {
        SpringApplication.run(BugtrackApplication.class, args);
    }

    // Tests can replace the clock to move time forward
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
