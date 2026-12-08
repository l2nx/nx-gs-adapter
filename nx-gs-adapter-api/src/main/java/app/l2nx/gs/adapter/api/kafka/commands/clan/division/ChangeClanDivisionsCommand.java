package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Adds the clan to the divisions in {@code add} and removes it from {@code remove}, all or nothing; repeating it
 * changes nothing, so no idempotency key. Gson bypasses the constructor, so the host re-checks that one set is
 * non-empty and no code is in both.
 */
public final class ChangeClanDivisionsCommand implements NxCommand<ChangeClanDivisionsResult> {

    private final long clanId;
    private final Set<String> add;
    private final Set<String> remove;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public ChangeClanDivisionsCommand(
            long clanId,
            @Nullable Set<String> add,
            @Nullable Set<String> remove,
            Instant deadline,
            CommandInitiator initiator) {
        if (clanId <= 0) {
            throw new IllegalArgumentException("clanId must be positive (got " + clanId + ")");
        }
        this.clanId = clanId;
        this.add = copyCodes("add", add);
        this.remove = copyCodes("remove", remove);
        if (this.add.isEmpty() && this.remove.isEmpty()) {
            throw new IllegalArgumentException("add and remove must not both be empty");
        }
        for (String code : this.add) {
            if (this.remove.contains(code)) {
                throw new IllegalArgumentException("code " + code + " is in both add and remove");
            }
        }
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    private static Set<String> copyCodes(String field, @Nullable Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.<String>emptySet();
        }
        // contains(null) throws on Set.of(...), so check the copy.
        Set<String> copy = new LinkedHashSet<String>(codes);
        if (copy.contains(null)) {
            throw new IllegalArgumentException(field + " must not contain null");
        }
        return Collections.unmodifiableSet(copy);
    }

    public long getClanId() {
        return clanId;
    }

    public Set<String> getAdd() {
        return add;
    }

    public Set<String> getRemove() {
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
        private @Nullable Set<String> add;
        private @Nullable Set<String> remove;
        private @Nullable Instant deadline;
        private @Nullable CommandInitiator initiator;

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder add(@Nullable Set<String> add) {
            this.add = add;
            return this;
        }

        public Builder remove(@Nullable Set<String> remove) {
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
