package co.techo.contracts.platform;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

@ApplicationScoped
public class ClockProducer {

    public static final ZoneId ZONE = ZoneId.of("America/Bogota");

    @Produces
    @Singleton
    Clock clock() {
        return Clock.tick(Clock.system(ZONE), Duration.ofNanos(1_000));
    }
}
