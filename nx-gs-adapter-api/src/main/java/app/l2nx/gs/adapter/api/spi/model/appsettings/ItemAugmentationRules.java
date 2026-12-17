package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

/** Augmenting an item of a character out of the game with a life stone: rolls and the apply of a candidate. */
public final class ItemAugmentationRules {

    public static final AppRules.Range CANDIDATE_TTL_SECONDS = AppRules.Range.between(30, 3600);

    private final boolean enabled;
    private final FeeRules rollFee;
    private final int candidateTtlSeconds;

    private ItemAugmentationRules(Builder b) {
        this.enabled = b.enabled;
        this.rollFee = b.rollFee.build("character.itemAugmentation.rollFee");
        CANDIDATE_TTL_SECONDS.check("character.itemAugmentation.candidateTtlSeconds", b.candidateTtlSeconds);
        this.candidateTtlSeconds = b.candidateTtlSeconds;
    }

    public boolean enabled() {
        return enabled;
    }

    /** Fee of one roll, taken whatever it draws; the apply is free. */
    public FeeRules rollFee() {
        return rollFee;
    }

    public Duration candidateTtl() {
        return Duration.ofSeconds(candidateTtlSeconds);
    }

    Builder toBuilder() {
        return new Builder(rollFee.toBuilder()).enabled(enabled).candidateTtlSeconds(candidateTtlSeconds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemAugmentationRules)) return false;
        ItemAugmentationRules that = (ItemAugmentationRules) o;
        return enabled == that.enabled
                && rollFee.equals(that.rollFee)
                && candidateTtlSeconds == that.candidateTtlSeconds;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, rollFee, candidateTtlSeconds);
    }

    @Override
    public String toString() {
        return "ItemAugmentationRules[enabled=" + enabled + ", rollFee=" + rollFee + ", candidateTtlSeconds="
                + candidateTtlSeconds + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private final FeeRules.Builder rollFee;
        private int candidateTtlSeconds = 300;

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

        public Builder candidateTtlSeconds(int candidateTtlSeconds) {
            this.candidateTtlSeconds = candidateTtlSeconds;
            return this;
        }

        ItemAugmentationRules build() {
            return new ItemAugmentationRules(this);
        }
    }
}
