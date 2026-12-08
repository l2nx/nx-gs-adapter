package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.clan.division.model.ClanDivisionPartRef;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Gives the clan the division parts in {@code add} and takes those in {@code remove}, all or nothing; a whole division
 * is every part the snapshot lists for it. The host checks only that each division and part exists, no combination
 * rule: which parts may coexist is the platform's policy, applied before sending. Repeating it changes nothing, so no
 * idempotency key. Gson bypasses the constructor, so the host re-checks every ref, that one list is non-empty and that
 * no ref repeats or is in both.
 */
public final class ChangeClanDivisionsCommand implements NxCommand<ChangeClanDivisionsResult> {

    private final long clanId;
    private final List<ClanDivisionPartRef> add;
    private final List<ClanDivisionPartRef> remove;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public ChangeClanDivisionsCommand(
            long clanId,
            @Nullable List<ClanDivisionPartRef> add,
            @Nullable List<ClanDivisionPartRef> remove,
            Instant deadline,
            CommandInitiator initiator) {
        if (clanId <= 0) {
            throw new IllegalArgumentException("clanId must be positive (got " + clanId + ")");
        }
        this.clanId = clanId;
        this.add = copyRefs("add", add);
        this.remove = copyRefs("remove", remove);
        if (this.add.isEmpty() && this.remove.isEmpty()) {
            throw new IllegalArgumentException("add and remove must not both be empty");
        }
        Set<ClanDivisionPartRef> removed = new HashSet<ClanDivisionPartRef>(this.remove);
        for (ClanDivisionPartRef ref : this.add) {
            if (removed.contains(ref)) {
                throw new IllegalArgumentException(ref + " is in both add and remove");
            }
        }
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    private static List<ClanDivisionPartRef> copyRefs(String field, @Nullable List<ClanDivisionPartRef> refs) {
        if (refs == null || refs.isEmpty()) {
            return Collections.<ClanDivisionPartRef>emptyList();
        }
        Set<ClanDivisionPartRef> seen = new HashSet<ClanDivisionPartRef>();
        for (ClanDivisionPartRef ref : refs) {
            if (ref == null) {
                throw new IllegalArgumentException(field + " must not contain null");
            }
            if (!seen.add(ref)) {
                throw new IllegalArgumentException(field + " repeats " + ref);
            }
        }
        return Collections.unmodifiableList(new ArrayList<ClanDivisionPartRef>(refs));
    }

    public long getClanId() {
        return clanId;
    }

    public List<ClanDivisionPartRef> getAdd() {
        return add;
    }

    public List<ClanDivisionPartRef> getRemove() {
        return remove;
    }

    public Instant getDeadline() {
        return deadline;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .clanId(clanId)
                .add(add)
                .remove(remove)
                .deadline(deadline)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangeClanDivisionsCommand)) return false;
        ChangeClanDivisionsCommand that = (ChangeClanDivisionsCommand) o;
        return clanId == that.clanId
                && Objects.equals(add, that.add)
                && Objects.equals(remove, that.remove)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clanId, add, remove, deadline, initiator);
    }

    @Override
    public String toString() {
        return "ChangeClanDivisionsCommand[clanId=" + clanId
                + ", add=" + add
                + ", remove=" + remove
                + ", deadline=" + deadline
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long clanId;
        private @Nullable List<ClanDivisionPartRef> add;
        private @Nullable List<ClanDivisionPartRef> remove;
        private @Nullable Instant deadline;
        private @Nullable CommandInitiator initiator;

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder add(@Nullable List<ClanDivisionPartRef> add) {
            this.add = add;
            return this;
        }

        public Builder remove(@Nullable List<ClanDivisionPartRef> remove) {
            this.remove = remove;
            return this;
        }

        public Builder deadline(Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder initiator(CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public ChangeClanDivisionsCommand build() {
            return new ChangeClanDivisionsCommand(clanId, add, remove, deadline, initiator);
        }
    }
}
