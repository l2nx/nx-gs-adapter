package app.l2nx.gs.adapter.api.kafka.events.clan.division;

import app.l2nx.gs.adapter.api.localization.LocalizedText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * One division of a {@link ClanDivisionSnapshotEvent}. {@code code} identifies it on the wire and in commands;
 * {@code name} is display only. {@code clanIds} is the full membership; empty means no clans.
 */
public final class ClanDivisionSnapshotEntry {

    private static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9_]*");

    private final String code;
    private final LocalizedText name;
    private final int sortOrder;
    private final List<Long> clanIds;

    public ClanDivisionSnapshotEntry(String code, LocalizedText name, int sortOrder, @Nullable List<Long> clanIds) {
        Objects.requireNonNull(code, "ClanDivisionSnapshotEntry.code is required");
        if (!CODE.matcher(code).matches()) {
            throw new IllegalArgumentException(
                    "ClanDivisionSnapshotEntry.code must be UPPER_SNAKE, got '" + code + "'");
        }
        this.code = code;
        this.name = Objects.requireNonNull(name, "ClanDivisionSnapshotEntry.name is required");
        this.sortOrder = sortOrder;
        this.clanIds = copyClanIds(code, clanIds);
    }

    private static List<Long> copyClanIds(String code, @Nullable List<Long> clanIds) {
        if (clanIds == null || clanIds.isEmpty()) {
            return Collections.<Long>emptyList();
        }
        Set<Long> seen = new HashSet<Long>();
        for (Long clanId : clanIds) {
            if (clanId == null) {
                throw new IllegalArgumentException("ClanDivisionSnapshotEntry.clanIds of " + code + " contain null");
            }
            if (!seen.add(clanId)) {
                throw new IllegalArgumentException(
                        "ClanDivisionSnapshotEntry.clanIds of " + code + " repeat " + clanId);
            }
        }
        return Collections.unmodifiableList(new ArrayList<Long>(clanIds));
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

    public List<Long> getClanIds() {
        return clanIds;
    }

    public Builder toBuilder() {
        return new Builder().code(code).name(name).sortOrder(sortOrder).clanIds(clanIds);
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
                && clanIds.equals(that.clanIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, sortOrder, clanIds);
    }

    @Override
    public String toString() {
        return "ClanDivisionSnapshotEntry[code=" + code
                + ", name=" + name
                + ", sortOrder=" + sortOrder
                + ", clanIds=" + clanIds + "]";
    }

    public static final class Builder {
        private @Nullable String code;
        private @Nullable LocalizedText name;
        private int sortOrder;
        private @Nullable List<Long> clanIds;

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

        public Builder clanIds(@Nullable List<Long> clanIds) {
            this.clanIds = clanIds;
            return this;
        }

        public ClanDivisionSnapshotEntry build() {
            return new ClanDivisionSnapshotEntry(code, name, sortOrder, clanIds);
        }
    }
}
