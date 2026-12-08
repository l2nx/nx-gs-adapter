package app.l2nx.gs.adapter.api.kafka.commands.clan.division.model;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionCode;
import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartKey;
import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One part of one division: the division {@code code} of the snapshot plus the key of its part ({@code type} + {@code npcId}). Gson bypasses
 * the constructor, so a Gson reader (the host) checks a received ref itself.
 */
public final class ClanDivisionPartRef {

    private final String code;
    private final ClanDivisionPartType type;
    private final @Nullable Integer npcId;

    public ClanDivisionPartRef(String code, ClanDivisionPartType type, @Nullable Integer npcId) {
        ClanDivisionCode.require("ClanDivisionPartRef.code", code);
        ClanDivisionPartKey key = new ClanDivisionPartKey(type, npcId);
        this.code = code;
        this.type = key.getType();
        this.npcId = key.getNpcId();
    }

    public String getCode() {
        return code;
    }

    public ClanDivisionPartType getType() {
        return type;
    }

    public @Nullable Integer getNpcId() {
        return npcId;
    }

    public Builder toBuilder() {
        return new Builder().code(code).type(type).npcId(npcId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionPartRef)) return false;
        ClanDivisionPartRef that = (ClanDivisionPartRef) o;
        return code.equals(that.code) && type == that.type && Objects.equals(npcId, that.npcId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, type, npcId);
    }

    @Override
    public String toString() {
        return "ClanDivisionPartRef[code=" + code + ", type=" + type + ", npcId=" + npcId + "]";
    }

    public static final class Builder {
        private @Nullable String code;
        private @Nullable ClanDivisionPartType type;
        private @Nullable Integer npcId;

        public Builder code(String code) {
            this.code = code;
            return this;
        }

        public Builder type(ClanDivisionPartType type) {
            this.type = type;
            return this;
        }

        public Builder npcId(@Nullable Integer npcId) {
            this.npcId = npcId;
            return this;
        }

        public ClanDivisionPartRef build() {
            return new ClanDivisionPartRef(code, type, npcId);
        }
    }
}
