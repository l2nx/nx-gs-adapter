package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Every refusal comes before anything is spent and carries a {@link BuyFromShopRefusal#REASON}. Gson bypasses the
 * constructor, so the host re-validates and refuses a malformed payload with {@code VALIDATION_FAILED}.
 */
public final class BuyFromShopCommand implements OwnerVerified, NxCommand<BuyFromShopResult> {

    private final long characterId;
    private final ShopType shopType;
    private final int shopId;
    private final long entryId;
    private final long count;
    private final List<ShopIngredient> expectedIngredients;
    private final Integer appFeePercent;
    private final @Nullable Fee acceptedAppFee;
    private final @Nullable Fee acceptedGameFee;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public BuyFromShopCommand(
            long characterId,
            ShopType shopType,
            int shopId,
            long entryId,
            long count,
            List<ShopIngredient> expectedIngredients,
            Integer appFeePercent,
            @Nullable Fee acceptedAppFee,
            @Nullable Fee acceptedGameFee,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        ShopArguments.requirePositive(characterId, "characterId");
        ShopArguments.requirePositive(shopId, "shopId");
        if (entryId < 0L) {
            throw new IllegalArgumentException("entryId must not be negative (got " + entryId + ")");
        }
        ShopArguments.requirePositive(count, "count");
        if (appFeePercent == null) {
            throw new IllegalArgumentException("appFeePercent is required");
        }
        if (appFeePercent < 0) {
            throw new IllegalArgumentException("appFeePercent must not be negative (got " + appFeePercent + ")");
        }
        this.characterId = characterId;
        this.shopType = Objects.requireNonNull(shopType, "shopType");
        this.shopId = shopId;
        this.entryId = entryId;
        this.count = count;
        this.expectedIngredients = ShopArguments.freezeNonEmpty(expectedIngredients, "expectedIngredients");
        this.appFeePercent = appFeePercent;
        this.acceptedAppFee = acceptedAppFee;
        this.acceptedGameFee = acceptedGameFee;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public ShopType getShopType() {
        return shopType;
    }

    public int getShopId() {
        return shopId;
    }

    /** {@code 0} is a valid id. */
    public long getEntryId() {
        return entryId;
    }

    public long getCount() {
        return count;
    }

    /**
     * The ingredients of one purchase as the app showed them; live ingredients that differ are {@code PRICE_CHANGED}
     * and nothing moves.
     */
    public List<ShopIngredient> getExpectedIngredients() {
        return expectedIngredients;
    }

    /**
     * Whole percent of the adena part of the price of all {@code count} purchases, burned; {@code 0} = no fee. Missing
     * (Gson bypasses the constructor) or negative is {@code VALIDATION_FAILED}, never read as {@code 0}.
     */
    public Integer getAppFeePercent() {
        return appFeePercent;
    }

    /** The fee the player agreed to; {@code null} when the app showed none. A higher fee is refused, never charged. */
    public @Nullable Fee getAcceptedAppFee() {
        return acceptedAppFee;
    }

    /**
     * The most game tax the player consented to; null when the app showed none. A higher tax is refused with
     * GAME_FEE_REQUIRED, never charged.
     */
    public @Nullable Fee getAcceptedGameFee() {
        return acceptedGameFee;
    }

    /** {@code true} relaxes only a lock on a paid item, as the rail allows. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /** Checked only before the host acts. */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries: a retry never buys twice. */
    public UUID getIdempotencyKey() {
        return idempotencyKey;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .shopType(shopType)
                .shopId(shopId)
                .entryId(entryId)
                .count(count)
                .expectedIngredients(expectedIngredients)
                .appFeePercent(appFeePercent)
                .acceptedAppFee(acceptedAppFee)
                .acceptedGameFee(acceptedGameFee)
                .ownerVerified(ownerVerified)
                .deadline(deadline)
                .idempotencyKey(idempotencyKey)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuyFromShopCommand)) return false;
        BuyFromShopCommand that = (BuyFromShopCommand) o;
        return characterId == that.characterId
                && shopId == that.shopId
                && entryId == that.entryId
                && count == that.count
                && ownerVerified == that.ownerVerified
                && shopType == that.shopType
                && Objects.equals(expectedIngredients, that.expectedIngredients)
                && Objects.equals(appFeePercent, that.appFeePercent)
                && Objects.equals(acceptedAppFee, that.acceptedAppFee)
                && Objects.equals(acceptedGameFee, that.acceptedGameFee)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                shopType,
                shopId,
                entryId,
                count,
                expectedIngredients,
                appFeePercent,
                acceptedAppFee,
                acceptedGameFee,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    @Override
    public String toString() {
        return "BuyFromShopCommand[characterId=" + characterId
                + ", shopType=" + shopType
                + ", shopId=" + shopId
                + ", entryId=" + entryId
                + ", count=" + count
                + ", expectedIngredients=" + expectedIngredients
                + ", appFeePercent=" + appFeePercent
                + ", acceptedAppFee=" + acceptedAppFee
                + ", acceptedGameFee=" + acceptedGameFee
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable ShopType shopType;
        private int shopId;
        private long entryId;
        private long count;
        private @Nullable List<ShopIngredient> expectedIngredients;
        private @Nullable Integer appFeePercent;
        private @Nullable Fee acceptedAppFee;
        private @Nullable Fee acceptedGameFee;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder shopType(@Nullable ShopType shopType) {
            this.shopType = shopType;
            return this;
        }

        public Builder shopId(int shopId) {
            this.shopId = shopId;
            return this;
        }

        public Builder entryId(long entryId) {
            this.entryId = entryId;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public Builder expectedIngredients(@Nullable List<ShopIngredient> expectedIngredients) {
            this.expectedIngredients = expectedIngredients;
            return this;
        }

        public Builder appFeePercent(@Nullable Integer appFeePercent) {
            this.appFeePercent = appFeePercent;
            return this;
        }

        public Builder acceptedAppFee(@Nullable Fee acceptedAppFee) {
            this.acceptedAppFee = acceptedAppFee;
            return this;
        }

        public Builder acceptedGameFee(@Nullable Fee acceptedGameFee) {
            this.acceptedGameFee = acceptedGameFee;
            return this;
        }

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder deadline(@Nullable Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder idempotencyKey(@Nullable UUID idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
            return this;
        }

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public BuyFromShopCommand build() {
            return new BuyFromShopCommand(
                    characterId,
                    shopType,
                    shopId,
                    entryId,
                    count,
                    expectedIngredients,
                    appFeePercent,
                    acceptedAppFee,
                    acceptedGameFee,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
