package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Never {@link ClanSubunitType#MAIN}. A {@code null} {@code name} or {@code leaderCharacterId} means unknown or not
 * set, never "erase"; a blank name becomes {@code null}.
 */
public final class ClanSubunitDbDto {

    private final ClanSubunitType type;
    private final @Nullable String name;
    private final @Nullable Long leaderCharacterId;

    public ClanSubunitDbDto(ClanSubunitType type, @Nullable String name, @Nullable Long leaderCharacterId) {
        if (type == null) {
            throw new IllegalArgumentException("ClanSubunitDbDto.type is required");
        }
        this.type = type;
        this.name = name == null || name.trim().isEmpty() ? null : name;
        this.leaderCharacterId = leaderCharacterId;
    }

    public ClanSubunitType getType() {
        return type;
    }

    public @Nullable String getName() {
        return name;
    }

    public @Nullable Long getLeaderCharacterId() {
        return leaderCharacterId;
    }

    public Builder toBuilder() {
        return new Builder().type(type).name(name).leaderCharacterId(leaderCharacterId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanSubunitDbDto)) return false;
        ClanSubunitDbDto that = (ClanSubunitDbDto) o;
        return type == that.type
                && Objects.equals(name, that.name)
                && Objects.equals(leaderCharacterId, that.leaderCharacterId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, name, leaderCharacterId);
    }

    @Override
    public String toString() {
        return "ClanSubunitDbDto[type=" + type + ", name=" + name + ", leaderCharacterId=" + leaderCharacterId + "]";
    }

    public static final class Builder {
        private @Nullable ClanSubunitType type;
        private @Nullable String name;
        private @Nullable Long leaderCharacterId;

        public Builder type(@Nullable ClanSubunitType type) {
            this.type = type;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public Builder leaderCharacterId(@Nullable Long leaderCharacterId) {
            this.leaderCharacterId = leaderCharacterId;
            return this;
        }

        public ClanSubunitDbDto build() {
            return new ClanSubunitDbDto(type, name, leaderCharacterId);
        }
    }
}
