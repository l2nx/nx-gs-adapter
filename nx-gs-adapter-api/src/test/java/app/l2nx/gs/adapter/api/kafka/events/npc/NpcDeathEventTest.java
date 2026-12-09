package app.l2nx.gs.adapter.api.kafka.events.npc;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import app.l2nx.gs.adapter.api.domain.command.channel.CommandChannelSnapshot;
import app.l2nx.gs.adapter.api.domain.party.PartySnapshot;
import app.l2nx.gs.adapter.api.domain.world.KillerType;
import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcDeathDrop;
import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcDeathParticipant;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class NpcDeathEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");
    private static final CharacterSnapshot KILLER = CharacterSnapshot.builder()
            .characterId(268415943L)
            .name("Cliodhna")
            .party(PartySnapshot.builder()
                    .partyId(UUID.fromString("018f5fa3-1e3d-7000-8000-0000000000a1"))
                    .leaderCharacterId(268415944L)
                    .build())
            .commandChannel(CommandChannelSnapshot.builder()
                    .commandChannelId(UUID.fromString("018f5fa3-1e3d-7000-8000-0000000000c1"))
                    .build())
            .build();
    private static final CharacterSnapshot HEALER =
            CharacterSnapshot.builder().characterId(268415944L).build();

    private static NpcDeathEvent.Builder event() {
        return NpcDeathEvent.builder()
                .eventId(EVENT_ID)
                .npcTemplateId(29028)
                .reflectionId(7L)
                .x(213_004)
                .y(-114_890)
                .z(-1_636)
                .killerType(KillerType.CHARACTER)
                .killer(KILLER)
                .participants(Arrays.asList(
                        NpcDeathParticipant.builder()
                                .character(KILLER)
                                .damage(145_820L)
                                .build(),
                        NpcDeathParticipant.builder()
                                .character(HEALER)
                                .damage(0L)
                                .build()))
                .dropOwner(HEALER)
                .drops(Arrays.asList(
                        NpcDeathDrop.builder()
                                .itemTemplateId(6660L)
                                .itemTemplateCount(1L)
                                .enchantLevel(0)
                                .build(),
                        NpcDeathDrop.builder()
                                .itemTemplateId(57L)
                                .itemTemplateCount(3_000_000_000L)
                                .build()));
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        NpcDeathEvent actual = event().build();

        assertEquals(EVENT_ID, actual.getEventId());
        assertEquals(29028, actual.getNpcTemplateId());
        assertEquals(Long.valueOf(7L), actual.getReflectionId());
        assertEquals(Integer.valueOf(213_004), actual.getX());
        assertEquals(Integer.valueOf(-114_890), actual.getY());
        assertEquals(Integer.valueOf(-1_636), actual.getZ());
        assertEquals(KillerType.CHARACTER, actual.getKillerType());
        assertEquals(KILLER, actual.getKiller());
        assertNull(actual.getKillerNpcTemplateId());
        assertEquals(KILLER, actual.getParticipants().get(0).getCharacter());
        assertEquals(145_820L, actual.getParticipants().get(0).getDamage());
        assertEquals(HEALER, actual.getDropOwner());
        assertEquals(6660L, actual.getDrops().get(0).getItemTemplateId());
        assertEquals(Integer.valueOf(0), actual.getDrops().get(0).getEnchantLevel());
        assertEquals(3_000_000_000L, actual.getDrops().get(1).getItemTemplateCount());
        assertEquals(actual, actual.toBuilder().build());
    }

    @Test
    void build_shouldKeepUnknownListsNull_andEmptyListsEmpty() {
        NpcDeathEvent unknown =
                NpcDeathEvent.builder().eventId(EVENT_ID).npcTemplateId(29028).build();
        NpcDeathEvent none = unknown.toBuilder()
                .participants(Collections.<NpcDeathParticipant>emptyList())
                .drops(Collections.<NpcDeathDrop>emptyList())
                .build();

        assertNull(unknown.getParticipants());
        assertNull(unknown.getDrops());
        assertNull(unknown.getDropOwner());
        assertEquals(Collections.emptyList(), none.getParticipants());
        assertEquals(Collections.emptyList(), none.getDrops());
    }

    @Test
    void build_shouldCopyTheListsUnmodifiable() {
        List<NpcDeathDrop> drops = new ArrayList<NpcDeathDrop>();
        drops.add(NpcDeathDrop.builder().itemTemplateId(57L).itemTemplateCount(1L).build());
        NpcDeathEvent actual = event().drops(drops).build();

        drops.add(NpcDeathDrop.builder().itemTemplateId(6660L).itemTemplateCount(1L).build());

        assertEquals(1, actual.getDrops().size());
        assertThrows(
                UnsupportedOperationException.class, () -> actual.getDrops().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> actual.getParticipants().clear());
    }

    static Stream<Arguments> invalidEvents() {
        return Stream.of(
                Arguments.of("no eventId", NullPointerException.class, event().eventId(null)),
                Arguments.of("zero npcTemplateId", IllegalArgumentException.class, event().npcTemplateId(0)),
                Arguments.of("negative npcTemplateId", IllegalArgumentException.class, event().npcTemplateId(-1)),
                Arguments.of(
                        "zero killerNpcTemplateId",
                        IllegalArgumentException.class,
                        event().killerType(KillerType.NPC).killer(null).killerNpcTemplateId(0)),
                Arguments.of(
                        "CHARACTER without killer",
                        IllegalArgumentException.class,
                        event().killer(null)),
                Arguments.of(
                        "killer without CHARACTER",
                        IllegalArgumentException.class,
                        event().killerType(KillerType.SELF)),
                Arguments.of(
                        "NPC without killerNpcTemplateId",
                        IllegalArgumentException.class,
                        event().killerType(KillerType.NPC).killer(null)),
                Arguments.of(
                        "killerNpcTemplateId without NPC",
                        IllegalArgumentException.class,
                        event().killerNpcTemplateId(29001)),
                Arguments.of(
                        "null participant",
                        NullPointerException.class,
                        event().participants(Collections.<NpcDeathParticipant>singletonList(null))),
                Arguments.of(
                        "null drop",
                        NullPointerException.class,
                        event().drops(Collections.<NpcDeathDrop>singletonList(null))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidEvents")
    void build_shouldReject_whenAFieldIsInvalid(
            String name, Class<? extends Throwable> expected, NpcDeathEvent.Builder builder) {
        assertThrows(expected, builder::build);
    }

    @Test
    void participant_shouldThrowNpe_whenCharacterIsNull() {
        NpcDeathParticipant.Builder builder = NpcDeathParticipant.builder().damage(1L);

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void participant_shouldReject_whenDamageIsNegative() {
        NpcDeathParticipant.Builder builder =
                NpcDeathParticipant.builder().character(HEALER).damage(-1L);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @ParameterizedTest(name = "itemTemplateId={0} count={1}")
    @CsvSource({"0, 1", "-1, 1", "57, 0", "57, -1"})
    void drop_shouldReject_whenTemplateOrCountIsNotPositive(long itemTemplateId, long count) {
        NpcDeathDrop.Builder builder =
                NpcDeathDrop.builder().itemTemplateId(itemTemplateId).itemTemplateCount(count);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        Gson gson = new Gson();
        NpcDeathEvent expected = event().build();

        String json = gson.toJson(expected);

        assertTrue(json.contains("\"killerType\":\"CHARACTER\""), json);
        assertEquals(expected, gson.fromJson(json, NpcDeathEvent.class));
    }

    @Test
    void jackson_shouldRoundtripThroughTheConstructor() throws Exception {
        ObjectMapper jackson =
                JsonMapper.builder().addModule(new ParameterNamesModule()).build();
        NpcDeathEvent expected = event().build();

        assertEquals(expected, jackson.readValue(jackson.writeValueAsString(expected), NpcDeathEvent.class));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(NpcDeathEvent.class)
                .withNonnullFields("eventId")
                .verify();
        EqualsVerifier.forClass(NpcDeathParticipant.class)
                .withNonnullFields("character")
                .verify();
        EqualsVerifier.forClass(NpcDeathDrop.class).verify();
    }
}
