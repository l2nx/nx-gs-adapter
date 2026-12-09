package app.l2nx.gs.adapter.api.domain.command.channel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.Gson;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CommandChannelSnapshotTest {

    private static final UUID COMMAND_CHANNEL_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-0000000000c1");

    @Test
    void constructor_shouldThrowNpe_whenCommandChannelIdIsNull() {
        CommandChannelSnapshot.Builder builder =
                CommandChannelSnapshot.builder().leaderCharacterId(1L);

        assertThrows(NullPointerException.class, builder::build);
    }

    @ParameterizedTest(name = "leaderCharacterId={0}")
    @CsvSource({"0", "-1"})
    void constructor_shouldReject_whenLeaderCharacterIdNotPositive(long leaderCharacterId) {
        CommandChannelSnapshot.Builder builder = CommandChannelSnapshot.builder()
                .commandChannelId(COMMAND_CHANNEL_ID)
                .leaderCharacterId(leaderCharacterId);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldLeaveAnUnknownLeaderNull() {
        assertNull(CommandChannelSnapshot.builder()
                .commandChannelId(COMMAND_CHANNEL_ID)
                .build()
                .getLeaderCharacterId());
    }

    @Test
    void gson_shouldRoundtripTheIdAndTheLeader() {
        Gson gson = new Gson();
        CommandChannelSnapshot expected = CommandChannelSnapshot.builder()
                .commandChannelId(COMMAND_CHANNEL_ID)
                .leaderCharacterId(5_000_000_002L)
                .build();

        String json = gson.toJson(expected);

        assertEquals(
                "{\"commandChannelId\":\"018f5fa3-1e3d-7000-8000-0000000000c1\",\"leaderCharacterId\":5000000002}",
                json);
        assertEquals(expected, gson.fromJson(json, CommandChannelSnapshot.class));
        assertEquals(expected, expected.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(CommandChannelSnapshot.class)
                .withNonnullFields("commandChannelId")
                .verify();
    }
}
