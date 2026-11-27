package tn.esprit.autoloc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableScheduling
public class SchedulingConfiguration {

    public static final String ZONE = "Africa/Tunis";

    @Bean
    public Clock schedulerClock() {
        return Clock.system(ZoneId.of(ZONE));
    }
}
