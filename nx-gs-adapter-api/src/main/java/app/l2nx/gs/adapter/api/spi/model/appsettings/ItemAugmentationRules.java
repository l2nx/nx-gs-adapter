package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import java.util.function.Consumer;

/** Augmenting an item of a character out of the game with a life stone: rolls and the apply of a candidate. */
public final class ItemAugmentationRules {

    private final boolean enabled;
    private final FeeRules rollFee;

    private ItemAugmentationRules(Builder b) {
        this.enabled = b.enabled;
        this.rollFee = b.rollFee.build("character.itemAugmentation.rollFee");
    }

    public boolean enabled() {
        return enabled;
    }

    /** Fee of one roll, taken whatever it draws; the apply is free. */
    public FeeRules rollFee() {
        return rollFee;
    }

    Builder toBuilder() {
        return new Builder(rollFee.toBuilder()).enabled(enabled);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemAugmentationRules)) return false;
        ItemAugmentationRules that = (ItemAugmentationRules) o;
        return enabled == that.enabled && rollFee.equals(that.rollFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, rollFee);
    }

    @Override
    public String toString() {
        return "ItemAugmentationRules[enabled=" + enabled + ", rollFee=" + rollFee + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private final FeeRules.Builder rollFee;

        Builder() {
            this(new FeeRules.Builder());
        }

        private Builder(FeeRules.Builder rollFee) {
            this.rollFee = rollFee;
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder rollFee(Consumer<FeeRules.Builder> change) {
            change.accept(rollFee);
            return this;
        }

        ItemAugmentationRules build() {
            return new ItemAugmentationRules(this);
        }
    }
}
