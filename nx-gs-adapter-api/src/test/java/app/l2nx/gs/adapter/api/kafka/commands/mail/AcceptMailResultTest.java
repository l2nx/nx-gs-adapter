package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.kafka.events.mail.MailItemMovement;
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
    void builder_shouldRoundtripAllFields() {
        AcceptMailResult original = AcceptMailResult.builder()
                .mailId(10243L)
                .items(Collections.singletonList(movement()))
                .codPaidAdena(1000L)
                .gameFee(Fee.of(57, 500L))
                .appFee(Fee.of(57, 50_000L))
                .build();

        assertEquals(original, original.toBuilder().build());
        assertEquals(10243L, original.getMailId());
        assertEquals(Collections.singletonList(movement()), original.getItems());
        assertEquals(1000L, original.getCodPaidAdena());
        assertEquals(Fee.of(57, 500L), original.getGameFee());
        assertEquals(Fee.of(57, 50_000L), original.getAppFee());
    }

    @Test
    void gson_shouldWriteFeesAsObjects() {
        AcceptMailResult original = AcceptMailResult.builder()
                .mailId(10243L)
                .codPaidAdena(1000L)
                .gameFee(Fee.of(57, 500L))
                .appFee(Fee.of(57, 50_000L))
                .build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"mailId\":10243,\"items\":[],\"codPaidAdena\":1000,"
                        + "\"gameFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":500},"
                        + "\"appFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":50000}}",
                json);
        assertEquals(original, GSON.fromJson(json, AcceptMailResult.class));
    }

    @Test
    void getItems_shouldBeEmptyAndUnmodifiable_whenOmitted() {
        AcceptMailResult result = AcceptMailResult.builder().mailId(1L).build();
        List<MailItemMovement> items = result.getItems();

        assertTrue(items.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> items.add(movement()));
    }

    @Test
    void constructor_shouldReject_whenCodPaidNegative() {
        assertThrows(IllegalArgumentException.class, () -> new AcceptMailResult(1L, null, -1L, null, null));
    }
}
