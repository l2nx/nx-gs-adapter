package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailItemMovement;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class AcceptMailResultTest {

    private static final Gson GSON = new Gson();

    private static MailItemMovement movement() {
        return new MailItemMovement(
                ItemSnapshot.builder().itemId(100L).itemTemplateId(57L).build(), 200L, 5000L);
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        AcceptMailResult original = AcceptMailResult.builder()
                .items(Collections.singletonList(movement()))
                .gameFee(Fee.of(57, 500L))
                .appFee(Fee.of(57, 50_000L))
                .build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"items\":[{\"item\":{\"itemId\":100,\"itemTemplateId\":57},\"newItemId\":200,\"count\":5000}],"
                        + "\"gameFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":500},"
                        + "\"appFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":50000}}",
                json);
        assertEquals(original, GSON.fromJson(json, AcceptMailResult.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void getItems_shouldBeEmptyAndUnmodifiable_whenOmitted() {
        List<MailItemMovement> items = AcceptMailResult.builder().build().getItems();

        assertTrue(items.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> items.add(movement()));
    }
}
