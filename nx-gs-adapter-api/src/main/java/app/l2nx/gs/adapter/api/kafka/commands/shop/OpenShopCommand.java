package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A read: no idempotency key, a retry opens again. Gson bypasses the constructor, so the host re-validates and refuses
 * a malformed payload with {@code VALIDATION_FAILED}.
 */
public final class OpenShopCommand implements OwnerVerified, NxCommand<OpenShopResult> {

    public static final int MAX_PATH = 8;

    private final long characterId;
    private final @Nullable String locale;
    private final ShopOpener opener;
    private final List<ShopClick> path;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public OpenShopCommand(
            long characterId,
            @Nullable String locale,
            ShopOpener opener,
            List<ShopClick> path,
            boolean ownerVerified,
            Instant deadline,
            CommandInitiator initiator) {
        ShopArguments.requirePositive(characterId, "characterId");
        ShopArguments.requireNotBlank(locale, "locale");
        this.characterId = characterId;
        this.locale = locale;
        this.opener = Objects.requireNonNull(opener, "opener");
        this.path = ShopArguments.freezePath(path);
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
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

    /** Empty: the answer is the opener's own dialog. */
    public List<ShopClick> getPath() {
        return path;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    public Instant getDeadline() {
        return deadline;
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
                .ownerVerified(ownerVerified)
                .deadline(deadline)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OpenShopCommand)) return false;
        OpenShopCommand that = (OpenShopCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(locale, that.locale)
                && Objects.equals(opener, that.opener)
                && Objects.equals(path, that.path)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, locale, opener, path, ownerVerified, deadline, initiator);
    }

    @Override
    public String toString() {
        return "OpenShopCommand[characterId=" + characterId + ", locale=" + locale + ", opener=" + opener + ", path="
                + path + ", ownerVerified=" + ownerVerified + ", deadline=" + deadline + ", initiator=" + initiator
                + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String locale;
        private @Nullable ShopOpener opener;
        private @Nullable List<ShopClick> path;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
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

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder deadline(@Nullable Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public OpenShopCommand build() {
            return new OpenShopCommand(characterId, locale, opener, path, ownerVerified, deadline, initiator);
        }
    }
}
