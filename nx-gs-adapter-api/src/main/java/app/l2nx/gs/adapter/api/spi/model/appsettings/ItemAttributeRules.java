package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import java.util.function.Consumer;

/** Enchanting an attribute into an item of a character out of the game, with attribute stones. */
public final class ItemAttributeRules {

    private final boolean enabled;
    private final FeeRules attemptFee;

    private ItemAttributeRules(Builder b) {
        this.enabled = b.enabled;
        this.attemptFee = b.attemptFee.build("character.itemAttribute.attemptFee");
    }

    public boolean enabled() {
        return enabled;
    }

    /** Fee of one attempt, taken whatever its outcome. */
    public FeeRules attemptFee() {
        return attemptFee;
    }

    Builder toBuilder() {
        return new Builder(attemptFee.toBuilder()).enabled(enabled);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemAttributeRules)) return false;
        ItemAttributeRules that = (ItemAttributeRules) o;
        return enabled == that.enabled && attemptFee.equals(that.attemptFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, attemptFee);
    }

    @Override
    public String toString() {
        return "ItemAttributeRules[enabled=" + enabled + ", attemptFee=" + attemptFee + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private final FeeRules.Builder attemptFee;

        Builder() {
            this(new FeeRules.Builder());
        }

        private Builder(FeeRules.Builder attemptFee) {
            this.attemptFee = attemptFee;
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder attemptFee(Consumer<FeeRules.Builder> change) {
            change.accept(attemptFee);
            return this;
        }

        ItemAttributeRules build() {
            return new ItemAttributeRules(this);
        }
    }
}
