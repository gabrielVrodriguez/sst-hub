package com.ssthub.infrastructure.config;

import javax.enterprise.context.ApplicationScoped;
import javax.enterprise.inject.Produces;
import javax.inject.Singleton;
import java.time.Clock;
import java.time.ZoneId;

/** Business dates ("today") follow Brazilian time, independent of the server's default time zone. */
@ApplicationScoped
public class ClockConfiguration {

    static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Sao_Paulo");

    @Produces
    @Singleton
    Clock clock() {
        return Clock.system(BUSINESS_ZONE);
    }
}
