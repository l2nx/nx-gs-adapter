package app.l2nx.gs.adapter.api.domain.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.Gson;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PartySnapshotTest {

    private static final UUID PARTY_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-0000000000a1");

    @Test
    void constructor_shouldThrowNpe_whenPartyIdIsNull() {
        PartySnapshot.Builder builder = PartySnapshot.builder().leaderCharacterId(1L);

        assertThrows(NullPointerException.class, builder::build);
    }

    @ParameterizedTest(name = "leaderCharacterId={0}")
    @CsvSource({"0", "-1"})
    void constructor_shouldReject_whenLeaderCharacterIdNotPositive(long leaderCharacterId) {
        PartySnapshot.Builder builder =
                PartySnapshot.builder().partyId(PARTY_ID).leaderCharacterId(leaderCharacterId);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldLeaveAnUnknownLeaderNull() {
        assertNull(PartySnapshot.builder().partyId(PARTY_ID).build().getLeaderCharacterId());
    }

    @Test
    void gson_shouldRoundtripTheIdAndTheLeader() {
        Gson gson = new Gson();
        PartySnapshot expected = PartySnapshot.builder()
                .partyId(PARTY_ID)
                .leaderCharacterId(5_000_000_001L)
                .build();

        String json = gson.toJson(expected);

        assertEquals("{\"partyId\":\"018f5fa3-1e3d-7000-8000-0000000000a1\",\"leaderCharacterId\":5000000001}", json);
        assertEquals(expected, gson.fromJson(json, PartySnapshot.class));
        assertEquals(expected, expected.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(PartySnapshot.class)
                .withNonnullFields("partyId")
                .verify();
    }
}
