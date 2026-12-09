package app.l2nx.gs.adapter.api.domain.npc;

import java.time.Duration;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Exactly one base, a {@code delay} after death or an occurrence of {@code schedule}, plus an optional random-moment
 * {@code window} after it. Blank schedule and zero window become {@code null}; Gson bypasses the constructor, so a
 * consumer re-checks what it depends on.
 */
public final class NpcRespawnRule {

    private final @Nullable Duration delay;
    private final @Nullable String schedule;
    private final @Nullable Duration window;

    public NpcRespawnRule(@Nullable Duration delay, @Nullable String schedule, @Nullable Duration window) {
        String scheduleOrNull = schedule == null || schedule.trim().isEmpty() ? null : schedule.trim();
        if ((delay == null) == (scheduleOrNull == null)) {
            throw new IllegalArgumentException("NpcRespawnRule takes exactly one of delay / schedule");
        }
        if (delay != null && (delay.isZero() || delay.isNegative())) {
            throw new IllegalArgumentException("NpcRespawnRule.delay must be positive, got " + delay);
        }
        if (window != null && window.isNegative()) {
            throw new IllegalArgumentException("NpcRespawnRule.window must not be negative, got " + window);
        }
        this.delay = delay;
        this.schedule = scheduleOrNull;
        this.window = window == null || window.isZero() ? null : window;
    }

    public @Nullable Duration getDelay() {
        return delay;
    }

    /**
     * RFC 5545 in UTC: {@code DTSTART:<UTC>Z} then one or more {@code RRULE:...} lines separated by {@code \n}, no
     * {@code TZID}; several {@code RRULE} lines are a union.
     */
    public @Nullable String getSchedule() {
        return schedule;
    }

    /** The same for every line of the schedule; a host whose slots differ in window sends no rule at all. */
    public @Nullable Duration getWindow() {
        return window;
    }

    public Builder toBuilder() {
        return new Builder().delay(delay).schedule(schedule).window(window);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NpcRespawnRule)) return false;
        NpcRespawnRule that = (NpcRespawnRule) o;
        return Objects.equals(delay, that.delay)
                && Objects.equals(schedule, that.schedule)
                && Objects.equals(window, that.window);
    }

    @Override
    public int hashCode() {
        return Objects.hash(delay, schedule, window);
    }

    @Override
    public String toString() {
        return "NpcRespawnRule[delay=" + delay + ", schedule=" + schedule + ", window=" + window + "]";
    }

    public static final class Builder {
        private @Nullable Duration delay;
        private @Nullable String schedule;
        private @Nullable Duration window;

        public Builder delay(@Nullable Duration delay) {
            this.delay = delay;
            return this;
        }

        public Builder schedule(@Nullable String schedule) {
            this.schedule = schedule;
            return this;
        }

        public Builder window(@Nullable Duration window) {
            this.window = window;
            return this;
        }

        public NpcRespawnRule build() {
            return new NpcRespawnRule(delay, schedule, window);
        }
    }
}
