package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * A character's complete list of saved teleport points. A consumer replaces the stored points and capacity with it: a
 * missing point is deleted. The producer sends no {@code DELETED} for this entity.
 */
public final class TeleportBookmarksDbDto {

    public static final String ENTITY_NAME = "teleportbookmarks";

    private final long characterId;
    private final int max;
    private final List<TeleportBookmarkDbDto> bookmarks;

    public TeleportBookmarksDbDto(long characterId, int max, List<TeleportBookmarkDbDto> bookmarks) {
        if (max < 0) {
            throw new IllegalArgumentException("TeleportBookmarksDbDto.max must not be negative, got " + max);
        }
        List<TeleportBookmarkDbDto> frozen = Collections.unmodifiableList(
                new ArrayList<TeleportBookmarkDbDto>(Objects.requireNonNull(bookmarks, "bookmarks")));
        requireDistinctPoints(frozen);
        this.characterId = characterId;
        this.max = max;
        this.bookmarks = frozen;
    }

    private static void requireDistinctPoints(List<TeleportBookmarkDbDto> rows) {
        Set<Integer> seen = new HashSet<Integer>();
        for (TeleportBookmarkDbDto row : rows) {
            if (row == null) {
                throw new IllegalArgumentException("TeleportBookmarksDbDto.bookmarks must not contain null");
            }
            if (!seen.add(row.getId())) {
                throw new IllegalArgumentException(
                        "TeleportBookmarksDbDto.bookmarks holds point " + row.getId() + " twice");
            }
        }
    }

    public long getCharacterId() {
        return characterId;
    }

    public int getMax() {
        return max;
    }

    /** Each id once; empty deletes every stored point. */
    public List<TeleportBookmarkDbDto> getBookmarks() {
        return bookmarks;
    }

    public Builder toBuilder() {
        return new Builder().characterId(characterId).max(max).bookmarks(bookmarks);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TeleportBookmarksDbDto)) return false;
        TeleportBookmarksDbDto that = (TeleportBookmarksDbDto) o;
        return characterId == that.characterId && max == that.max && Objects.equals(bookmarks, that.bookmarks);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, max, bookmarks);
    }

    @Override
    public String toString() {
        return "TeleportBookmarksDbDto[characterId=" + characterId + ", max=" + max + ", bookmarks=" + bookmarks + "]";
    }

    public static final class Builder {
        private long characterId;
        private int max;
        private @Nullable List<TeleportBookmarkDbDto> bookmarks;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder max(int max) {
            this.max = max;
            return this;
        }

        public Builder bookmarks(@Nullable List<TeleportBookmarkDbDto> bookmarks) {
            this.bookmarks = bookmarks;
            return this;
        }

        public TeleportBookmarksDbDto build() {
            return new TeleportBookmarksDbDto(characterId, max, bookmarks);
        }
    }
}
