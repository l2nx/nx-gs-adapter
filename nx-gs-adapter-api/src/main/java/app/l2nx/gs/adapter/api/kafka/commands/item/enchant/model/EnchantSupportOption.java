package app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A support item stack of the character the engine accepts with the scroll on one target. */
public final class EnchantSupportOption {

    private final long supportItemId;
    private final long supportItemTemplateId;
    private final @Nullable Double successChancePercent;
    private final @Nullable Boolean safe;

    public EnchantSupportOption(
            long supportItemId,
            long supportItemTemplateId,
            @Nullable Double successChancePercent,
            @Nullable Boolean safe) {
        if (supportItemId <= 0) {
            throw new IllegalArgumentException("supportItemId must be positive (got " + supportItemId + ")");
        }
        if (supportItemTemplateId <= 0) {
            throw new IllegalArgumentException(
                    "supportItemTemplateId must be positive (got " + supportItemTemplateId + ")");
        }
        EnchantTarget.requireChance(successChancePercent);
        this.supportItemId = supportItemId;
        this.supportItemTemplateId = supportItemTemplateId;
        this.successChancePercent = successChancePercent;
        this.safe = safe;
    }

    public long getSupportItemId() {
        return supportItemId;
    }

    public long getSupportItemTemplateId() {
        return supportItemTemplateId;
    }

    /** The chance with this support item; {@code null} when the host cannot tell it before an attempt. */
    public @Nullable Double getSuccessChancePercent() {
        return successChancePercent;
    }

    /** {@code true} when the attempt with this support item cannot fail; {@code null} when the host does not tell it. */
    public @Nullable Boolean getSafe() {
        return safe;
    }

    public Builder toBuilder() {
        return new Builder()
                .supportItemId(supportItemId)
                .supportItemTemplateId(supportItemTemplateId)
                .successChancePercent(successChancePercent)
                .safe(safe);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EnchantSupportOption)) return false;
        EnchantSupportOption that = (EnchantSupportOption) o;
        return supportItemId == that.supportItemId
                && supportItemTemplateId == that.supportItemTemplateId
                && Objects.equals(successChancePercent, that.successChancePercent)
                && Objects.equals(safe, that.safe);
    }

    @Override
    public int hashCode() {
        return Objects.hash(supportItemId, supportItemTemplateId, successChancePercent, safe);
    }

    @Override
    public String toString() {
        return "EnchantSupportOption[supportItemId=" + supportItemId
                + ", supportItemTemplateId=" + supportItemTemplateId
                + ", successChancePercent=" + successChancePercent
                + ", safe=" + safe + "]";
    }

    public static final class Builder {
        private long supportItemId;
        private long supportItemTemplateId;
        private @Nullable Double successChancePercent;
        private @Nullable Boolean safe;

        public Builder supportItemId(long supportItemId) {
            this.supportItemId = supportItemId;
            return this;
        }

        public Builder supportItemTemplateId(long supportItemTemplateId) {
            this.supportItemTemplateId = supportItemTemplateId;
            return this;
        }

        public Builder successChancePercent(@Nullable Double successChancePercent) {
            this.successChancePercent = successChancePercent;
            return this;
        }

        public Builder safe(@Nullable Boolean safe) {
            this.safe = safe;
            return this;
        }

        public EnchantSupportOption build() {
            return new EnchantSupportOption(supportItemId, supportItemTemplateId, successChancePercent, safe);
        }
    }
}
