package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantScrollType;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantTarget;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * {@code scrollType} and {@code failureOutcome} are set together, or both {@code null} when the host does not disclose
 * them before an attempt (a headless protocol). The platform filters nothing itself: an item is a target exactly when
 * the engine's pre-attempt check passes for it.
 */
public final class ListEnchantTargetsResult {

    private final @Nullable EnchantScrollType scrollType;
    private final @Nullable EnchantFailureOutcome failureOutcome;
    private final List<EnchantTarget> targets;

    public ListEnchantTargetsResult(
            @Nullable EnchantScrollType scrollType,
            @Nullable EnchantFailureOutcome failureOutcome,
            List<EnchantTarget> targets) {
        if ((scrollType == null) != (failureOutcome == null)) {
            throw new IllegalArgumentException(
                    "scrollType and failureOutcome are set together or not at all (scrollType=" + scrollType
                            + ", failureOutcome=" + failureOutcome + ")");
        }
        this.scrollType = scrollType;
        this.failureOutcome = failureOutcome;
        this.targets = EnchantArguments.freeze(targets, "targets");
    }

    public @Nullable EnchantScrollType getScrollType() {
        return scrollType;
    }

    /** What a failure with this scroll (and support item) does to the item. */
    public @Nullable EnchantFailureOutcome getFailureOutcome() {
        return failureOutcome;
    }

    /** Empty when nothing can be enchanted; at most the picked item when the command named one. */
    public List<EnchantTarget> getTargets() {
        return targets;
    }

    public Builder toBuilder() {
        return new Builder()
                .scrollType(scrollType)
                .failureOutcome(failureOutcome)
                .targets(targets);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ListEnchantTargetsResult)) return false;
        ListEnchantTargetsResult that = (ListEnchantTargetsResult) o;
        return scrollType == that.scrollType
                && failureOutcome == that.failureOutcome
                && Objects.equals(targets, that.targets);
    }

    @Override
    public int hashCode() {
        return Objects.hash(scrollType, failureOutcome, targets);
    }

    @Override
    public String toString() {
        return "ListEnchantTargetsResult[scrollType=" + scrollType
                + ", failureOutcome=" + failureOutcome
                + ", targets=" + targets + "]";
    }

    public static final class Builder {
        private @Nullable EnchantScrollType scrollType;
        private @Nullable EnchantFailureOutcome failureOutcome;
        private @Nullable List<EnchantTarget> targets;

        public Builder scrollType(@Nullable EnchantScrollType scrollType) {
            this.scrollType = scrollType;
            return this;
        }

        public Builder failureOutcome(@Nullable EnchantFailureOutcome failureOutcome) {
            this.failureOutcome = failureOutcome;
            return this;
        }

        public Builder targets(@Nullable List<EnchantTarget> targets) {
            this.targets = targets;
            return this;
        }

        public ListEnchantTargetsResult build() {
            return new ListEnchantTargetsResult(scrollType, failureOutcome, targets);
        }
    }
}
