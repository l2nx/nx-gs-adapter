package app.l2nx.gs.adapter.api.domain.fee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.Gson;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FeeTest {

    private static final Gson GSON = new Gson();

    @ParameterizedTest(name = "itemTemplateId={0}, itemTemplateCount={1}")
    @CsvSource({"0, 1", "-1, 1", "57, 0", "57, -1"})
    void of_shouldReject_whenIdOrCountNotPositive(int itemTemplateId, long itemTemplateCount) {
        assertThrows(IllegalArgumentException.class, () -> Fee.of(itemTemplateId, itemTemplateCount));
    }

    @Test
    void gson_shouldRoundtripTheWireShape() {
        Fee expected = Fee.of(57, 50_000L);

        String json = GSON.toJson(expected);

        assertEquals("{\"itemTemplateId\":57,\"itemTemplateCount\":50000}", json);
        assertEquals(expected, GSON.fromJson(json, Fee.class));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(Fee.class).verify();
    }
}
