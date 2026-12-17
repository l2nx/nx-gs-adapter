package app.l2nx.gs.adapter.api.domain.item;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Option ids resolve against the platform gd option catalog. Options are reported compacted in the engine's order: an
 * engine that filled only the second slot reports that option as {@code option1Id}. An augmentation with no option is
 * {@code null}, never {@code option1Id = 0}.
 */
public final class ItemAugmentation {

    private final int option1Id;
    private final @Nullable Integer option2Id;

    public ItemAugmentation(int option1Id, @Nullable Integer option2Id) {
        this.option1Id = option1Id;
        this.option2Id = option2Id;
    }

    public int getOption1Id() {
        return option1Id;
    }

    /** {@code null} when the augmentation carries one option. */
    public @Nullable Integer getOption2Id() {
        return option2Id;
    }

    public Builder toBuilder() {
        return new Builder().option1Id(option1Id).option2Id(option2Id);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemAugmentation)) return false;
        ItemAugmentation that = (ItemAugmentation) o;
        return option1Id == that.option1Id && Objects.equals(option2Id, that.option2Id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(option1Id, option2Id);
    }

    @Override
    public String toString() {
        return "ItemAugmentation[option1Id=" + option1Id + ", option2Id=" + option2Id + "]";
    }

    public static final class Builder {
        private int option1Id;
        private @Nullable Integer option2Id;

        public Builder option1Id(int option1Id) {
            this.option1Id = option1Id;
            return this;
        }

        public Builder option2Id(@Nullable Integer option2Id) {
            this.option2Id = option2Id;
            return this;
        }

        public ItemAugmentation build() {
            return new ItemAugmentation(option1Id, option2Id);
        }
    }
}
