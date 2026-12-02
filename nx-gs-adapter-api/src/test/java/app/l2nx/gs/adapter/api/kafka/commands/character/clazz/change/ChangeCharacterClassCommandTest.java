package app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassTier;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change.model.ClassChangeRefusalReason;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChangeCharacterClassCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-11-29T12:00:00Z");
    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000021");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static ChangeCharacterClassCommand.Builder command() {
        return ChangeCharacterClassCommand.builder()
                .characterId(5_000_000_000L)
                .clazz(new CharacterClassRef(CharacterClass.SPELLSINGER, CharacterClassTier.SECOND))
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static ChangeCharacterClassResult.Builder result() {
        return ChangeCharacterClassResult.builder()
                .previousClass(new CharacterClassRef(CharacterClass.TREASURE_HUNTER, CharacterClassTier.SECOND))
                .clazz(new CharacterClassRef(CharacterClass.SPELLSINGER, CharacterClassTier.SECOND))
                .level(76);
    }

    static Stream<Arguments> missingRequired() {
        return Stream.of(
                missing("command clazz", () -> command().clazz(null).build()),
                missing("command deadline", () -> command().deadline(null).build()),
                missing(
                        "command idempotencyKey",
                        () -> command().idempotencyKey(null).build()),
                missing("command initiator", () -> command().initiator(null).build()),
                missing(
                        "result previousClass",
                        () -> result().previousClass(null).build()),
                missing("result clazz", () -> result().clazz(null).build()));
    }

    private static Arguments missing(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingRequired")
    void build_shouldThrow_whenARequiredFieldIsNull(String name, Executable build) {
        assertThrows(NullPointerException.class, build);
    }

    @Nested
    class Command {

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(longs = {0, -1})
        void build_shouldThrow_whenCharacterIdIsNotPositive(long characterId) {
            ChangeCharacterClassCommand.Builder builder = command().characterId(characterId);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ChangeCharacterClassCommand.class).verify();
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            ChangeCharacterClassCommand expected = command().build();

            assertEquals(5_000_000_000L, expected.getCharacterId());
            assertEquals(
                    new CharacterClassRef(CharacterClass.SPELLSINGER, CharacterClassTier.SECOND), expected.getClazz());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected.hashCode(), expected.toBuilder().build().hashCode());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ChangeCharacterClassCommand.class));
        }

        @Test
        void gson_shouldWriteTheClassAsTokenAndTier() {
            JsonObject json = GSON.toJsonTree(command().build()).getAsJsonObject();

            assertEquals(
                    "{\"clazz\":\"SPELLSINGER\",\"tier\":\"SECOND\"}",
                    json.get("clazz").toString());
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            ChangeCharacterClassResult actual = result().build();

            assertEquals(
                    new CharacterClassRef(CharacterClass.TREASURE_HUNTER, CharacterClassTier.SECOND),
                    actual.getPreviousClass());
            assertEquals(
                    new CharacterClassRef(CharacterClass.SPELLSINGER, CharacterClassTier.SECOND), actual.getClazz());
            assertEquals(76, actual.getLevel());
            assertEquals(actual, actual.toBuilder().build());
            assertEquals(actual, GSON.fromJson(GSON.toJson(actual), ChangeCharacterClassResult.class));
        }
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "FEATURE_DISABLED",
                    "CHARACTER_ONLINE",
                    "CHARACTER_BANNED",
                    "CHARACTER_JAILED",
                    "DEAD",
                    "CLASS_NOT_OWNED",
                    "ALREADY_ACTIVE",
                    "NOT_IN_PEACE_ZONE"));
            Set<String> actual = new HashSet<String>();
            for (ClassChangeRefusalReason reason : ClassChangeRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void reasonKey_shouldBeTheWireName() {
            assertEquals("reason", ClassChangeRefusal.REASON);
        }
    }
}
