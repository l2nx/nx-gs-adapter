package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A teleport point saved in the game ("My Teleports"); the producer turns an empty name or tag into {@code null}. */
public final class TeleportBookmarkDbDto {

    private final int id;
    private final int x;
    private final int y;
    private final int z;
    private final @Nullable String name;
    private final int icon;
    private final @Nullable String tag;

    public TeleportBookmarkDbDto(int id, int x, int y, int z, @Nullable String name, int icon, @Nullable String tag) {
        if (id <= 0) {
            throw new IllegalArgumentException("TeleportBookmarkDbDto.id must be positive, got " + id);
        }
        this.id = id;
        this.x = x;
        this.y = y;
        this.z = z;
        this.name = requireNotBlank(name, "name");
        this.icon = icon;
        this.tag = requireNotBlank(tag, "tag");
    }

    private static @Nullable String requireNotBlank(@Nullable String value, String field) {
        if (value != null && value.trim().isEmpty()) {
            throw new IllegalArgumentException("TeleportBookmarkDbDto." + field + " must be null, not blank");
        }
        return value;
    }

    /** Unique within the character; the {@code bookmarkId} of a teleport command. */
    public int getId() {
        return id;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    /** {@code null} when the game sends none. */
    public @Nullable String getName() {
        return name;
    }

    public int getIcon() {
        return icon;
    }

    /** {@code null} when the player set none. */
    public @Nullable String getTag() {
        return tag;
    }

    public Builder toBuilder() {
        return new Builder().id(id).x(x).y(y).z(z).name(name).icon(icon).tag(tag);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TeleportBookmarkDbDto)) return false;
        TeleportBookmarkDbDto that = (TeleportBookmarkDbDto) o;
        return id == that.id
                && x == that.x
                && y == that.y
                && z == that.z
                && icon == that.icon
                && Objects.equals(name, that.name)
                && Objects.equals(tag, that.tag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, x, y, z, name, icon, tag);
    }

    @Override
    public String toString() {
        return "TeleportBookmarkDbDto[id=" + id
                + ", x=" + x + ", y=" + y + ", z=" + z
                + ", name=" + name
                + ", icon=" + icon
                + ", tag=" + tag + "]";
    }

    public static final class Builder {
        private int id;
        private int x;
        private int y;
        private int z;
        private @Nullable String name;
        private int icon;
        private @Nullable String tag;

        public Builder id(int id) {
            this.id = id;
            return this;
        }

        public Builder x(int x) {
            this.x = x;
            return this;
        }

        public Builder y(int y) {
            this.y = y;
            return this;
        }

        public Builder z(int z) {
            this.z = z;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public Builder icon(int icon) {
            this.icon = icon;
            return this;
        }

        public Builder tag(@Nullable String tag) {
            this.tag = tag;
            return this;
        }

        public TeleportBookmarkDbDto build() {
            return new TeleportBookmarkDbDto(id, x, y, z, name, icon, tag);
        }
    }
}
