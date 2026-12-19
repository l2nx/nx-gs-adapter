package app.l2nx.gs.adapter.api.kafka.sync.settings.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.Gson;
import java.util.function.Consumer;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MailSettingsTest {

    private static Stream<Consumer<MailSettings.Builder>> negativeValues() {
        return Stream.of(
                b -> b.feeAdena(-1L),
                b -> b.feeAdenaPerAttachment(-1L),
                b -> b.maxTitleLength(-1),
                b -> b.maxBodyLength(-1),
                b -> b.maxAttachments(-1));
    }

    @ParameterizedTest(name = "[{index}]")
    @MethodSource("negativeValues")
    void build_shouldRejectNegativeValue(Consumer<MailSettings.Builder> change) {
        MailSettings.Builder builder = MailSettings.builder();
        change.accept(builder);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void gson_shouldKeepTheGroup_whenOnlyThePresenceIsKnown() {
        MailSettings unknown = MailSettings.builder().build();

        assertEquals("{}", new Gson().toJson(unknown));
        assertEquals(unknown, new Gson().fromJson("{}", MailSettings.class));
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        MailSettings original = new MailSettings(0L, 1_000L, 128, 512, 8);

        String json = new Gson().toJson(original);

        assertEquals(
                "{\"feeAdena\":0,\"feeAdenaPerAttachment\":1000,\"maxTitleLength\":128,\"maxBodyLength\":512,"
                        + "\"maxAttachments\":8}",
                json);
        assertEquals(original, new Gson().fromJson(json, MailSettings.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(MailSettings.class).verify();
    }
}
