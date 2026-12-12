package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantEntry;
import java.util.List;
import java.util.Objects;

/**
 * The pairs that fit now, empty when nothing fits. The platform filters nothing itself: a pair is an entry exactly when
 * the engine's pre-attempt check passes for it.
 */
public final class CheckEnchantItemAttributeResult {

    private final List<AttributeEnchantEntry> entries;

    public CheckEnchantItemAttributeResult(List<AttributeEnchantEntry> entries) {
        this.entries = AttributeArguments.freeze(entries, "entries");
    }

    /** At most the named pair when the command named a stone and an item. */
    public List<AttributeEnchantEntry> getEntries() {
        return entries;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CheckEnchantItemAttributeResult)) return false;
        CheckEnchantItemAttributeResult that = (CheckEnchantItemAttributeResult) o;
        return Objects.equals(entries, that.entries);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entries);
    }

    @Override
    public String toString() {
        return "CheckEnchantItemAttributeResult[entries=" + entries + "]";
    }
}
