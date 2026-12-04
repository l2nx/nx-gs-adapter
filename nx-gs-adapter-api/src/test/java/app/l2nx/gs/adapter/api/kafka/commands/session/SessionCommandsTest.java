package app.l2nx.gs.adapter.api.kafka.commands.session;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.session.model.SessionCredential;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SessionCommandsTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-04T12:00:00Z");
    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000002");
    private static final UUID SESSION = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000003");
    private static final String SEALED = "c2VhbGVkLXNlY3JldA";
    private static final SessionCredential CREDENTIAL =
            SessionCredential.builder().login("player1").sealedCredential(SEALED).build();
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static StartSessionCommand.Builder start() {
        return StartSessionCommand.builder()
                .characterId(5_000_000_000L)
                .credential(CREDENTIAL)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static StopSessionCommand.Builder stop() {
        return StopSessionCommand.builder()
                .sessionId(SESSION)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static SyncAccountCharactersCommand.Builder sync() {
        return SyncAccountCharactersCommand.builder()
                .login("player1")
                .credential(CREDENTIAL)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    @Nested
    class StartSession {

        @Test
        void build_shouldThrow_whenARequiredFieldIsNull() {
            assertThrows(NullPointerException.class, () -> start().deadline(null).build());
            assertThrows(NullPointerException.class, () -> start().idempotencyKey(null).build());
            assertThrows(NullPointerException.class, () -> start().initiator(null).build());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(StartSessionCommand.class).verify();
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            StartSessionCommand cmd = start().build();

            assertEquals(5_000_000_000L, cmd.getCharacterId());
            assertEquals(CREDENTIAL, cmd.getCredential());
            assertTrue(cmd.isOwnerVerified());
            assertEquals(DEADLINE, cmd.getDeadline());
            assertEquals(KEY, cmd.getIdempotencyKey());
            assertEquals(TestInitiators.USER, cmd.getInitiator());
            assertTrue(cmd.ownerScoped());
            assertEquals(cmd, cmd.toBuilder().build());
            assertEquals(cmd, GSON.fromJson(GSON.toJson(cmd), StartSessionCommand.class));
        }

        @Test
        void gson_shouldRoundtrip_whenNoCredential() {
            StartSessionCommand original = start().credential(null).build();

            String json = GSON.toJson(original);

            assertFalse(json.contains("credential"), json);
            assertEquals(original, GSON.fromJson(json, StartSessionCommand.class));
        }

        @Test
        void toString_shouldNotPrintTheSealedCredential() {
            assertFalse(start().build().toString().contains(SEALED));
        }

        @Test
        void result_shouldRoundtrip() {
            StartSessionResult result = StartSessionResult.builder().sessionId(SESSION).build();

            assertEquals(SESSION, result.getSessionId());
            assertEquals(result, result.toBuilder().build());
            assertEquals(result, GSON.fromJson(GSON.toJson(result), StartSessionResult.class));
            assertThrows(NullPointerException.class, () -> new StartSessionResult(null));
            EqualsVerifier.forClass(StartSessionResult.class).verify();
        }
    }

    @Nested
    class StopSession {

        @Test
        void build_shouldThrow_whenARequiredFieldIsNull() {
            assertThrows(NullPointerException.class, () -> stop().sessionId(null).build());
            assertThrows(NullPointerException.class, () -> stop().deadline(null).build());
            assertThrows(NullPointerException.class, () -> stop().idempotencyKey(null).build());
            assertThrows(NullPointerException.class, () -> stop().initiator(null).build());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(StopSessionCommand.class).verify();
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            StopSessionCommand cmd = stop().build();

            assertEquals(SESSION, cmd.getSessionId());
            assertTrue(cmd.isOwnerVerified());
            assertEquals(DEADLINE, cmd.getDeadline());
            assertEquals(KEY, cmd.getIdempotencyKey());
            assertEquals(TestInitiators.USER, cmd.getInitiator());
            assertTrue(cmd.ownerScoped());
            assertEquals(cmd, cmd.toBuilder().build());
            assertEquals(cmd, GSON.fromJson(GSON.toJson(cmd), StopSessionCommand.class));
        }

        @Test
        void result_shouldRoundtrip() {
            StopSessionResult result = StopSessionResult.builder().stopped(false).build();

            assertFalse(result.isStopped());
            assertEquals(result, result.toBuilder().build());
            assertEquals(result, GSON.fromJson(GSON.toJson(result), StopSessionResult.class));
            assertNotEquals(result, new StopSessionResult(true));
            EqualsVerifier.forClass(StopSessionResult.class).verify();
        }
    }

    @Nested
    class SyncAccountCharacters {

        @Test
        void build_shouldThrow_whenARequiredFieldIsNull() {
            assertThrows(NullPointerException.class, () -> sync().login(null).build());
            assertThrows(NullPointerException.class, () -> sync().deadline(null).build());
            assertThrows(NullPointerException.class, () -> sync().initiator(null).build());
        }

        @ParameterizedTest(name = "login=''{0}''")
        @ValueSource(strings = {"", "  "})
        void build_shouldThrow_whenLoginIsBlank(String login) {
            assertThrows(IllegalArgumentException.class, () -> sync().login(login).credential(null).build());
        }

        @Test
        void build_shouldThrow_whenTheCredentialIsOfAnotherAccount() {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> sync().credential(new SessionCredential("player2", SEALED)).build());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(SyncAccountCharactersCommand.class).verify();
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            SyncAccountCharactersCommand cmd = sync().build();

            assertEquals("player1", cmd.getLogin());
            assertEquals(CREDENTIAL, cmd.getCredential());
            assertTrue(cmd.isOwnerVerified());
            assertEquals(DEADLINE, cmd.getDeadline());
            assertEquals(TestInitiators.USER, cmd.getInitiator());
            assertTrue(cmd.ownerScoped());
            assertEquals(cmd, cmd.toBuilder().build());
            assertEquals(cmd, GSON.fromJson(GSON.toJson(cmd), SyncAccountCharactersCommand.class));
        }

        @Test
        void toString_shouldNotPrintTheSealedCredential() {
            assertFalse(sync().build().toString().contains(SEALED));
        }

        @Test
        void result_shouldRoundtrip() {
            SyncAccountCharactersResult result = SyncAccountCharactersResult.builder()
                    .characterIds(Arrays.asList(1L, 5_000_000_000L))
                    .build();

            assertEquals(Arrays.asList(1L, 5_000_000_000L), result.getCharacterIds());
            assertEquals(result, result.toBuilder().build());
            assertEquals(result, GSON.fromJson(GSON.toJson(result), SyncAccountCharactersResult.class));
            assertThrows(NullPointerException.class, () -> new SyncAccountCharactersResult(null));
            EqualsVerifier.forClass(SyncAccountCharactersResult.class).verify();
        }

        @Test
        void result_shouldNotFollowTheCallersList() {
            List<Long> ids = new ArrayList<Long>(Arrays.asList(1L, 2L));
            SyncAccountCharactersResult result = new SyncAccountCharactersResult(ids);

            ids.add(3L);

            assertEquals(Arrays.asList(1L, 2L), result.getCharacterIds());
            assertThrows(UnsupportedOperationException.class, () -> result.getCharacterIds().add(4L));
        }
    }

    @Nested
    class Credential {

        @Test
        void build_shouldThrow_whenARequiredFieldIsNull() {
            assertThrows(NullPointerException.class, () -> new SessionCredential(null, SEALED));
            assertThrows(NullPointerException.class, () -> new SessionCredential("player1", null));
        }

        @ParameterizedTest(name = "value=''{0}''")
        @ValueSource(strings = {"", "  "})
        void build_shouldThrow_whenAFieldIsBlank(String value) {
            assertThrows(IllegalArgumentException.class, () -> new SessionCredential(value, SEALED));
            assertThrows(IllegalArgumentException.class, () -> new SessionCredential("player1", value));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(SessionCredential.class).verify();
        }

        @Test
        void toString_shouldPrintTheLoginOnly() {
            assertFalse(CREDENTIAL.toString().contains(SEALED));
            assertTrue(CREDENTIAL.toString().contains("player1"));
        }
    }
}
