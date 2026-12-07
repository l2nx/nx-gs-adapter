package app.l2nx.gs.adapter.api.kafka.sync.db.alliance;

import java.util.Arrays;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Wire DTO for one alliance, payload of {@code SyncEvent<AllianceDbDto>}. {@code crest} is PNG bytes, as in
 * {@code ClanDbDto.crest}.
 */
public final class AllianceDbDto {

    private final long id;
    private final String name;
    private final byte @Nullable [] crest;

    public AllianceDbDto(long id, String name, byte @Nullable [] crest) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "AllianceDbDto.name is required");
        if (name.trim().isEmpty()) {
            throw new IllegalArgumentException("AllianceDbDto.name must not be blank");
        }
        this.crest = crest;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public byte @Nullable [] getCrest() {
        return crest;
    }

    public Builder toBuilder() {
        return new Builder().id(id).name(name).crest(crest);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AllianceDbDto)) return false;
        AllianceDbDto that = (AllianceDbDto) o;
        return id == that.id && name.equals(that.name) && Arrays.equals(crest, that.crest);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(id, name);
        result = 31 * result + Arrays.hashCode(crest);
        return result;
    }

    @Override
    public String toString() {
        return "AllianceDbDto[id=" + id
                + ", name=" + name
                + ", crest=" + (crest == null ? "null" : "byte[" + crest.length + "]") + "]";
    }

    public static final class Builder {
        private long id;
        private @Nullable String name;
        private byte @Nullable [] crest;

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder crest(byte @Nullable [] crest) {
            this.crest = crest;
            return this;
        }

        public AllianceDbDto build() {
            return new AllianceDbDto(id, name, crest);
        }
    }
}
