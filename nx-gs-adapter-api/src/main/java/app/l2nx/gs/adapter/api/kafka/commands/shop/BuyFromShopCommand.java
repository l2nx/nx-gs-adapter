package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Gson bypasses the constructor, so the host re-validates and refuses a malformed payload with
 * {@code VALIDATION_FAILED}.
 */
public final class BuyFromShopCommand implements OwnerVerified, NxCommand<BuyFromShopResult> {

    private final long characterId;
    private final @Nullable String locale;
    private final ShopOpener opener;
    private final List<ShopClick> path;
    private final ShopType shopType;
    private final int shopId;
    private final long entryId;
    private final long amount;
    private final List<ShopIngredient> expectedIngredients;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public BuyFromShopCommand(
            long characterId,
            @Nullable String locale,
            ShopOpener opener,
            List<ShopClick> path,
            ShopType shopType,
            int shopId,
            long entryId,
            long amount,
            List<ShopIngredient> expectedIngredients,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        ShopArguments.requirePositive(characterId, "characterId");
        ShopArguments.requireNotBlank(locale, "locale");
        ShopArguments.requirePositive(shopId, "shopId");
        ShopArguments.requireEntryId(entryId);
        ShopArguments.requirePositive(amount, "amount");
        this.characterId = characterId;
        this.locale = locale;
        this.opener = Objects.requireNonNull(opener, "opener");
        this.path = ShopArguments.freezePath(path);
        this.shopType = Objects.requireNonNull(shopType, "shopType");
        this.shopId = shopId;
        this.entryId = entryId;
        this.amount = amount;
        this.expectedIngredients = ShopArguments.freezeNonEmpty(expectedIngredients, "expectedIngredients");
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    /** Language of the app user; {@code null}: the server's default. */
    public @Nullable String getLocale() {
        return locale;
    }

    public ShopOpener getOpener() {
        return opener;
    }

    public List<ShopClick> getPath() {
        return path;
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

    /** How many times the entry is bought. */
    public long getAmount() {
        return amount;
    }

    /**
     * For one purchase, not for {@code amount} of them, as the app showed them; live ones that differ are
     * {@code PRICE_CHANGED} and nothing is spent.
     */
    public List<ShopIngredient> getExpectedIngredients() {
        return expectedIngredients;
    }

    /** {@code true} relaxes only a lock on a paid item. */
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
                .locale(locale)
                .opener(opener)
                .path(path)
                .shopType(shopType)
                .shopId(shopId)
                .entryId(entryId)
                .amount(amount)
                .expectedIngredients(expectedIngredients)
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
                && amount == that.amount
                && ownerVerified == that.ownerVerified
                && Objects.equals(locale, that.locale)
                && Objects.equals(opener, that.opener)
                && Objects.equals(path, that.path)
                && shopType == that.shopType
                && Objects.equals(expectedIngredients, that.expectedIngredients)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                locale,
                opener,
                path,
                shopType,
                shopId,
                entryId,
                amount,
                expectedIngredients,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    @Override
    public String toString() {
        return "BuyFromShopCommand[characterId=" + characterId + ", locale=" + locale + ", opener=" + opener + ", path="
                + path + ", shopType=" + shopType + ", shopId=" + shopId + ", entryId=" + entryId + ", amount=" + amount
                + ", expectedIngredients=" + expectedIngredients + ", ownerVerified=" + ownerVerified + ", deadline="
                + deadline + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String locale;
        private @Nullable ShopOpener opener;
        private @Nullable List<ShopClick> path;
        private @Nullable ShopType shopType;
        private int shopId;
        private long entryId;
        private long amount;
        private @Nullable List<ShopIngredient> expectedIngredients;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder locale(@Nullable String locale) {
            this.locale = locale;
            return this;
        }

        public Builder opener(@Nullable ShopOpener opener) {
            this.opener = opener;
            return this;
        }

        public Builder path(@Nullable List<ShopClick> path) {
            this.path = path;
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

        public Builder amount(long amount) {
            this.amount = amount;
            return this;
        }

        public Builder expectedIngredients(@Nullable List<ShopIngredient> expectedIngredients) {
            this.expectedIngredients = expectedIngredients;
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
                    locale,
                    opener,
                    path,
                    shopType,
                    shopId,
                    entryId,
                    amount,
                    expectedIngredients,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
