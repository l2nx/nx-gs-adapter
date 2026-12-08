package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TeleportBookmarksDbDtoTest {

    private static final long CHARACTER = 268_481_234L;

    private static TeleportBookmarkDbDto.Builder bookmark(int id) {
        return TeleportBookmarkDbDto.builder()
                .id(id)
                .x(82_698)
                .y(148_638)
                .z(-3_473)
                .name("Giran")
                .icon(1)
                .tag("GI");
    }

    private static TeleportBookmarksDbDto.Builder bookmarks(TeleportBookmarkDbDto... rows) {
        return TeleportBookmarksDbDto.builder().characterId(CHARACTER).max(9).bookmarks(Arrays.asList(rows));
    }

    static Stream<Arguments> malformedRows() {
        return Stream.of(
                invalid(
                        "null list",
                        NullPointerException.class,
                        () -> bookmarks().bookmarks(null).build()),
                invalid(
                        "null element",
                        IllegalArgumentException.class,
                        () -> bookmarks(bookmark(1).build(), null).build()),
                invalid(
                        "duplicate id",
                        IllegalArgumentException.class,
                        () -> bookmarks(
                                        bookmark(1).build(),
                                        bookmark(1).name("Aden").build())
                                .build()),
                invalid(
                        "negative max",
                        IllegalArgumentException.class,
                        () -> bookmarks().max(-1).build()),
                invalid(
                        "zero id",
                        IllegalArgumentException.class,
                        () -> bookmark(0).build()),
                invalid(
                        "negative id",
                        IllegalArgumentException.class,
                        () -> bookmark(-1).build()),
                invalid("empty name", IllegalArgumentException.class, () -> bookmark(1).name("").build()),
                invalid("blank name", IllegalArgumentException.class, () -> bookmark(1).name("  ").build()),
                invalid("empty tag", IllegalArgumentException.class, () -> bookmark(1).tag("").build()),
                invalid("blank tag", IllegalArgumentException.class, () -> bookmark(1).tag("  ").build()));
    }

    private static Arguments invalid(String name, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(name, expected, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("malformedRows")
    void build_shouldReject_whenARowIsMalformed(
            String name, Class<? extends Exception> expected, Executable build) {
        assertThrows(expected, build);
    }

    @Nested
    class Construction {

        @Test
        void build_shouldKeepAnUnnamedPointWithoutTag() {
            TeleportBookmarkDbDto actual = bookmark(1).name(null).tag(null).build();

            assertNull(actual.getName());
            assertNull(actual.getTag());
        }

        @Test
        void build_shouldKeepAnEmptyList_whenNoPointIsSaved() {
            TeleportBookmarksDbDto actual = bookmarks().max(0).build();

            assertTrue(actual.getBookmarks().isEmpty());
            assertEquals(0, actual.getMax());
        }

        @Test
        void bookmarks_shouldBeUnmodifiableAndDefensivelyCopied() {
            List<TeleportBookmarkDbDto> source = new ArrayList<TeleportBookmarkDbDto>();
            source.add(bookmark(1).build());
            TeleportBookmarksDbDto actual = bookmarks().bookmarks(source).build();

            source.clear();

            assertEquals(Collections.singletonList(bookmark(1).build()), actual.getBookmarks());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.getBookmarks().add(bookmark(2).build()));
        }
    }

    @Test
    void gson_shouldRoundtrip() {
        TeleportBookmarksDbDto original = bookmarks(
                        bookmark(1).build(),
                        bookmark(2).name(null).tag(null).icon(4).build())
                .build();
        Gson gson = new Gson();

        TeleportBookmarksDbDto actual = gson.fromJson(gson.toJson(original), TeleportBookmarksDbDto.class);

        assertEquals(original, actual);
        assertEquals(original, original.toBuilder().build());
        assertEquals(bookmark(1).build(), bookmark(1).build().toBuilder().build());
        assertEquals("teleportbookmarks", TeleportBookmarksDbDto.ENTITY_NAME);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(TeleportBookmarksDbDto.class).verify();
        EqualsVerifier.forClass(TeleportBookmarkDbDto.class).verify();
    }
}
