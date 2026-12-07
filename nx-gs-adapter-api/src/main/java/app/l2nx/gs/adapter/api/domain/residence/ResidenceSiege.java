package app.l2nx.gs.adapter.api.domain.residence;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * {@code schedule} is the recurring rule, set only for a residence whose sieges recur; {@code startsAt} is the next or
 * current siege the game has already fixed, which may differ from the rule. Every field is {@code null} when unknown;
 * a blank {@code schedule} becomes {@code null}.
 */
public final class ResidenceSiege {

    private final @Nullable String schedule;
    private final @Nullable Instant startsAt;
    private final @Nullable Instant registrationEndsAt;
    private final @Nullable Instant endsAt;

    public ResidenceSiege(
            @Nullable String schedule,
            @Nullable Instant startsAt,
            @Nullable Instant registrationEndsAt,
            @Nullable Instant endsAt) {
        this.schedule = schedule == null || schedule.trim().isEmpty() ? null : schedule;
        this.startsAt = startsAt;
        this.registrationEndsAt = registrationEndsAt;
        this.endsAt = endsAt;
    }

    /**
     * RFC 5545 in UTC: {@code DTSTART:<UTC>Z} then {@code RRULE:...}, no {@code TZID}. The host republishes the rule
     * when its clock offset changes.
     */
    public @Nullable String getSchedule() {
        return schedule;
    }

    public @Nullable Instant getStartsAt() {
        return startsAt;
    }

    public @Nullable Instant getRegistrationEndsAt() {
        return registrationEndsAt;
    }

    public @Nullable Instant getEndsAt() {
        return endsAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .schedule(schedule)
                .startsAt(startsAt)
                .registrationEndsAt(registrationEndsAt)
                .endsAt(endsAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ResidenceSiege)) return false;
        ResidenceSiege that = (ResidenceSiege) o;
        return Objects.equals(schedule, that.schedule)
                && Objects.equals(startsAt, that.startsAt)
                && Objects.equals(registrationEndsAt, that.registrationEndsAt)
                && Objects.equals(endsAt, that.endsAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(schedule, startsAt, registrationEndsAt, endsAt);
    }

    @Override
    public String toString() {
        return "ResidenceSiege[schedule=" + schedule
                + ", startsAt=" + startsAt
                + ", registrationEndsAt=" + registrationEndsAt
                + ", endsAt=" + endsAt + "]";
    }

    public static final class Builder {
        private @Nullable String schedule;
        private @Nullable Instant startsAt;
        private @Nullable Instant registrationEndsAt;
        private @Nullable Instant endsAt;

        public Builder schedule(@Nullable String schedule) {
            this.schedule = schedule;
            return this;
        }

        public Builder startsAt(@Nullable Instant startsAt) {
            this.startsAt = startsAt;
            return this;
        }

        public Builder registrationEndsAt(@Nullable Instant registrationEndsAt) {
            this.registrationEndsAt = registrationEndsAt;
            return this;
        }

        public Builder endsAt(@Nullable Instant endsAt) {
            this.endsAt = endsAt;
            return this;
        }

        public ResidenceSiege build() {
            return new ResidenceSiege(schedule, startsAt, registrationEndsAt, endsAt);
        }
    }
}
