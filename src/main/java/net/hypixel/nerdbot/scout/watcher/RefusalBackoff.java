package net.hypixel.nerdbot.scout.watcher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

final class RefusalBackoff {

    private static final Duration INITIAL_WAIT = Duration.ofMinutes(5);
    private static final Duration MAX_WAIT = Duration.ofHours(1);
    /**
     * A refusal is recorded slightly after its poll began. Without this, the poll due right when the
     * wait ends would be skipped and the wait would last a whole extra interval.
     */
    private static final Duration POLL_TOLERANCE = Duration.ofSeconds(30);
    private static final int MAX_CONSECUTIVE_REFUSALS = 5;

    private final Clock clock;
    private int consecutiveRefusals;
    private Instant nextAttempt;

    RefusalBackoff(Clock clock) {
        this.clock = clock;
    }

    synchronized Duration recordRefusal(Duration retryAfter) {
        consecutiveRefusals = Math.min(consecutiveRefusals + 1, MAX_CONSECUTIVE_REFUSALS);
        Duration wait = INITIAL_WAIT.multipliedBy(1L << (consecutiveRefusals - 1));
        wait = wait.compareTo(MAX_WAIT) > 0 ? MAX_WAIT : wait;

        if (retryAfter != null && retryAfter.compareTo(wait) > 0) {
            wait = retryAfter.compareTo(MAX_WAIT) > 0 ? MAX_WAIT : retryAfter;
        }

        nextAttempt = clock.instant().plus(wait);
        return wait;
    }

    synchronized boolean shouldWait() {
        return nextAttempt != null && clock.instant().isBefore(nextAttempt.minus(POLL_TOLERANCE));
    }

    synchronized boolean reset() {
        boolean wasRefused = consecutiveRefusals > 0;
        consecutiveRefusals = 0;
        nextAttempt = null;
        return wasRefused;
    }
}
