package app.l2nx.gs.adapter.api.kafka.events.clan;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.alliance.AllianceSnapshot;
import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import app.l2nx.gs.adapter.api.domain.clan.ClanSnapshot;
import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import app.l2nx.gs.adapter.api.kafka.events.clan.model.ClanLogMetadataKey;
import app.l2nx.gs.adapter.api.kafka.events.clan.model.ClanLogType;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ClanLogEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");

    private static ClanLogEvent.Builder valid() {
        return ClanLogEvent.builder().eventId(EVENT_ID).clanId(268476304L).type(ClanLogType.MEMBER_JOINED.name());
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        CharacterSnapshot character =
                CharacterSnapshot.builder().characterId(10L).name("Joiner").build();
        CharacterSnapshot actor =
                CharacterSnapshot.builder().characterId(11L).name("Leader").build();
        ClanSnapshot opponent =
                ClanSnapshot.builder().clanId(77L).name("Rivals").build();
        AllianceSnapshot alliance =
                AllianceSnapshot.builder().allianceId(5L).name("Union").build();
        Map<String, String> metadata = new LinkedHashMap<String, String>();
        metadata.put(ClanLogMetadataKey.SUBUNIT.key(), ClanSubunitType.ACADEMY.name());

        ClanLogEvent event = valid().character(character)
                .actor(actor)
                .opponentClan(opponent)
                .alliance(alliance)
                .metadata(metadata)
                .build();

        assertEquals(EVENT_ID, event.getEventId());
        assertEquals(268476304L, event.getClanId());
        assertEquals("MEMBER_JOINED", event.getType());
        assertEquals(character, event.getCharacter());
        assertEquals(actor, event.getActor());
        assertEquals(opponent, event.getOpponentClan());
        assertEquals(alliance, event.getAlliance());
        assertEquals(metadata, event.getMetadata());
        assertEquals(event, event.toBuilder().build());
    }

    @Test
    void optionalFields_shouldBeNull_whenTheSourceDoesNotKnowThem() {
        ClanLogEvent event = valid().build();

        assertNull(event.getCharacter());
        assertNull(event.getActor());
        assertNull(event.getOpponentClan());
        assertNull(event.getAlliance());
        assertNull(event.getMetadata());
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                Arguments.of("eventId null", valid().eventId(null)),
                Arguments.of("clanId zero", valid().clanId(0L)),
                Arguments.of("type null", valid().type(null)),
                Arguments.of("type blank", valid().type(" ")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenARequiredFieldIsMissing(String name, ClanLogEvent.Builder builder) {
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void build_shouldKeepAnUnknownType() {
        ClanLogEvent event = valid().type("CLAN_RENAMED").build();

        assertEquals("CLAN_RENAMED", event.getType());
        assertNull(ClanLogType.fromToken(event.getType()));
    }

    @Test
    void getMetadata_shouldBeAnUnmodifiableCopyOfTheSourceMap() {
        Map<String, String> source = new LinkedHashMap<String, String>();
        source.put(ClanLogMetadataKey.LEVEL.key(), "5");
        ClanLogEvent event = valid().metadata(source).build();

        source.put(ClanLogMetadataKey.NAME.key(), "X");

        assertEquals(1, event.getMetadata().size());
        assertThrows(
                UnsupportedOperationException.class, () -> event.getMetadata().put("k", "v"));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanLogEvent.class)
                .withNonnullFields("eventId", "type")
                .verify();
    }
}
