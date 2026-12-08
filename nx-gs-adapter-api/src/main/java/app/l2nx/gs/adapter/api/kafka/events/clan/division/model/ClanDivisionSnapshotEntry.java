package app.l2nx.gs.adapter.api.kafka.events.clan.division.model;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionCode;
import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartKey;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * {@code code} identifies the division on the wire and in commands; {@code name} is display only. No two
 * {@code parts} share a key. {@code clans} is every clan holding at least one part, each {@code missing} key the key
 * of one of {@code parts}.
 */
public final class ClanDivisionSnapshotEntry {

    private final String code;
    private final LocalizedText name;
    private final int sortOrder;
    private final List<ClanDivisionPart> parts;
    private final List<ClanDivisionClan> clans;

    public ClanDivisionSnapshotEntry(
            String code,
            LocalizedText name,
            int sortOrder,
            @Nullable List<ClanDivisionPart> parts,
            @Nullable List<ClanDivisionClan> clans) {
        this.code = ClanDivisionCode.require("ClanDivisionSnapshotEntry.code", code);
        this.name = Objects.requireNonNull(name, "ClanDivisionSnapshotEntry.name is required");
        this.sortOrder = sortOrder;
        this.parts = copyParts(code, parts);
        this.clans = copyClans(code, this.parts, clans);
    }

    private static List<ClanDivisionPart> copyParts(String code, @Nullable List<ClanDivisionPart> parts) {
        if (parts == null || parts.isEmpty()) {
            throw new IllegalArgumentException("ClanDivisionSnapshotEntry.parts of " + code + " must not be empty");
        }
        Set<ClanDivisionPartKey> keys = new HashSet<ClanDivisionPartKey>();
        for (ClanDivisionPart part : parts) {
            if (part == null) {
                throw new IllegalArgumentException("ClanDivisionSnapshotEntry.parts of " + code + " contain null");
            }
            if (!keys.add(part.key())) {
                throw new IllegalArgumentException(
                        "ClanDivisionSnapshotEntry.parts of " + code + " repeat key " + part.key());
            }
        }
        return Collections.unmodifiableList(new ArrayList<ClanDivisionPart>(parts));
    }

    private static List<ClanDivisionClan> copyClans(
            String code, List<ClanDivisionPart> parts, @Nullable List<ClanDivisionClan> clans) {
        if (clans == null || clans.isEmpty()) {
            return Collections.<ClanDivisionClan>emptyList();
        }
        Set<ClanDivisionPartKey> keys = new HashSet<ClanDivisionPartKey>();
        for (ClanDivisionPart part : parts) {
            keys.add(part.key());
        }
        Set<Long> seen = new HashSet<Long>();
        for (ClanDivisionClan clan : clans) {
            if (clan == null) {
                throw new IllegalArgumentException("ClanDivisionSnapshotEntry.clans of " + code + " contain null");
            }
            if (!seen.add(clan.getClanId())) {
                throw new IllegalArgumentException(
                        "ClanDivisionSnapshotEntry.clans of " + code + " repeat " + clan.getClanId());
            }
            if (!keys.containsAll(clan.getMissing())) {
                throw new IllegalArgumentException("ClanDivisionSnapshotEntry.clans of " + code + ": clan "
                        + clan.getClanId() + " misses a part the division does not have");
            }
        }
        return Collections.unmodifiableList(new ArrayList<ClanDivisionClan>(clans));
    }

    public String getCode() {
        return code;
    }

    public LocalizedText getName() {
        return name;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public List<ClanDivisionPart> getParts() {
        return parts;
    }

    public List<ClanDivisionClan> getClans() {
        return clans;
    }

    public Builder toBuilder() {
        return new Builder()
                .code(code)
                .name(name)
                .sortOrder(sortOrder)
                .parts(parts)
                .clans(clans);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionSnapshotEntry)) return false;
        ClanDivisionSnapshotEntry that = (ClanDivisionSnapshotEntry) o;
        return sortOrder == that.sortOrder
                && code.equals(that.code)
                && name.equals(that.name)
                && parts.equals(that.parts)
                && clans.equals(that.clans);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, sortOrder, parts, clans);
    }

    @Override
    public String toString() {
        return "ClanDivisionSnapshotEntry[code=" + code
                + ", name=" + name
                + ", sortOrder=" + sortOrder
                + ", parts=" + parts
                + ", clans=" + clans + "]";
    }

    public static final class Builder {
        private @Nullable String code;
        private @Nullable LocalizedText name;
        private int sortOrder;
        private @Nullable List<ClanDivisionPart> parts;
        private @Nullable List<ClanDivisionClan> clans;

        public Builder code(String code) {
            this.code = code;
            return this;
        }

        public Builder name(LocalizedText name) {
            this.name = name;
            return this;
        }

        public Builder sortOrder(int sortOrder) {
            this.sortOrder = sortOrder;
            return this;
        }

        public Builder parts(@Nullable List<ClanDivisionPart> parts) {
            this.parts = parts;
            return this;
        }

        public Builder clans(@Nullable List<ClanDivisionClan> clans) {
            this.clans = clans;
            return this;
        }

        public ClanDivisionSnapshotEntry build() {
            return new ClanDivisionSnapshotEntry(code, name, sortOrder, parts, clans);
        }
    }
}
