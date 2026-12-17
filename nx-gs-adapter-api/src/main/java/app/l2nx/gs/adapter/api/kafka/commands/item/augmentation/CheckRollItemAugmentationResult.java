package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationCandidate;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationRollEntry;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The platform filters nothing itself: a pair is an entry exactly when the engine's pre-roll check passes for it.
 */
public final class CheckRollItemAugmentationResult {

    private final List<AugmentationRollEntry> entries;
    private final @Nullable AugmentationCandidate candidate;

    public CheckRollItemAugmentationResult(
            List<AugmentationRollEntry> entries, @Nullable AugmentationCandidate candidate) {
        this.entries = AugmentationArguments.freeze(entries, "entries");
        this.candidate = candidate;
    }

    /** At most the named pair when the command named a life stone and an item. */
    public List<AugmentationRollEntry> getEntries() {
        return entries;
    }

    /** The character's valid candidate in either check mode, whatever life stones it holds; {@code null} when none. */
    public @Nullable AugmentationCandidate getCandidate() {
        return candidate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CheckRollItemAugmentationResult)) return false;
        CheckRollItemAugmentationResult that = (CheckRollItemAugmentationResult) o;
        return Objects.equals(entries, that.entries) && Objects.equals(candidate, that.candidate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entries, candidate);
    }

    @Override
    public String toString() {
        return "CheckRollItemAugmentationResult[entries=" + entries + ", candidate=" + candidate + "]";
    }
}
