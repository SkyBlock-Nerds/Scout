package net.hypixel.nerdbot.scout.watcher;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefusalBackoffTest {

    @Test
    void increasesWaitAndCapsItAtOneHour() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        RefusalBackoff backoff = new RefusalBackoff(clock);

        assertEquals(Duration.ofMinutes(5), backoff.recordRefusal(null));
        assertEquals(Duration.ofMinutes(10), backoff.recordRefusal(null));
        assertEquals(Duration.ofMinutes(20), backoff.recordRefusal(null));
        assertEquals(Duration.ofMinutes(40), backoff.recordRefusal(null));
        assertEquals(Duration.ofHours(1), backoff.recordRefusal(null));
        assertEquals(Duration.ofHours(1), backoff.recordRefusal(null));
    }

    @Test
    void honoursLongerRetryAfterAndResetsAfterSuccess() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        RefusalBackoff backoff = new RefusalBackoff(clock);

        assertEquals(Duration.ofMinutes(45), backoff.recordRefusal(Duration.ofMinutes(45)));
        assertTrue(backoff.shouldWait());
        clock.advance(Duration.ofMinutes(45));
        assertFalse(backoff.shouldWait());
        assertTrue(backoff.reset());
        assertFalse(backoff.reset());
        assertEquals(Duration.ofMinutes(5), backoff.recordRefusal(null));
        assertEquals(Duration.ofHours(1), backoff.recordRefusal(Duration.ofHours(2)));
    }

    @Test
    void allowsThePollDueWhenTheWaitEnds() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        RefusalBackoff backoff = new RefusalBackoff(clock);

        clock.advance(Duration.ofSeconds(2));
        backoff.recordRefusal(null);
        clock.advance(Duration.ofMinutes(4));
        assertTrue(backoff.shouldWait());
        clock.advance(Duration.ofSeconds(58));
        assertFalse(backoff.shouldWait());
    }

    private static final class MutableClock extends Clock {

        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }

        private void advance(Duration duration) {
            instant = instant.plus(duration);
        }
    }
}
