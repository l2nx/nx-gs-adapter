package app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Where a teleport goes. The constructor validates only types this api knows, so a newer token passes and the host
 * refuses it with {@code DESTINATION_UNSUPPORTED}.
 */
public final class TeleportDestination {

    private final String type;
    private final @Nullable Integer bookmarkId;

    public TeleportDestination(String type, @Nullable Integer bookmarkId) {
        Objects.requireNonNull(type, "type");
        if (type.trim().isEmpty()) {
            throw new IllegalArgumentException("TeleportDestination.type must not be blank");
        }
        if (TeleportDestinationType.fromToken(type) == TeleportDestinationType.BOOKMARK
                && (bookmarkId == null || bookmarkId <= 0)) {
            throw new IllegalArgumentException("A BOOKMARK destination needs a positive bookmarkId, got " + bookmarkId);
        }
        this.type = type;
        this.bookmarkId = bookmarkId;
    }

    /** A {@link TeleportDestinationType} token, kept a string so a token from a later api release still reads. */
    public String getType() {
        return type;
    }

    /** The {@code id} of the character's {@code teleport-bookmark}; required, positive, for {@code BOOKMARK}. */
    public @Nullable Integer getBookmarkId() {
        return bookmarkId;
    }

    public Builder toBuilder() {
        return new Builder().type(type).bookmarkId(bookmarkId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TeleportDestination)) return false;
        TeleportDestination that = (TeleportDestination) o;
        return Objects.equals(type, that.type) && Objects.equals(bookmarkId, that.bookmarkId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, bookmarkId);
    }

    @Override
    public String toString() {
        return "TeleportDestination[type=" + type + ", bookmarkId=" + bookmarkId + "]";
    }

    public static final class Builder {
        private @Nullable String type;
        private @Nullable Integer bookmarkId;

        public Builder type(@Nullable String type) {
            this.type = type;
            return this;
        }

        public Builder type(TeleportDestinationType type) {
            this.type = type.name();
            return this;
        }

        public Builder bookmarkId(@Nullable Integer bookmarkId) {
            this.bookmarkId = bookmarkId;
            return this;
        }

        public TeleportDestination build() {
            return new TeleportDestination(type, bookmarkId);
        }
    }
}
