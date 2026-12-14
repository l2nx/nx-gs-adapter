package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.SoldLine;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SellToPrivateStoreResultTest {

    private static final Gson GSON = new Gson();

    private static SoldLine soldLine() {
        return SoldLine.builder()
                .item(ItemSnapshot.builder().itemId(1L).itemTemplateId(57L).build())
                .count(1L)
                .unitPriceAdena(100L)
                .build();
    }

    private static Fee adena(long count) {
        return Fee.of(57, count);
    }

    private static SellToPrivateStoreResult.Builder valid() {
        return SellToPrivateStoreResult.builder()
                .itemsTotalAdena(100L)
                .sellerAppFee(adena(5L))
                .receivedTotalAdena(95L)
                .buyerAppFee(adena(10L))
                .sold(Collections.singletonList(soldLine()))
                .storeClosed(false)
                .mailId(42L);
    }

    @ParameterizedTest(name = "items={0}, sellerFee={1}, received={2}")
    @CsvSource({"100, 5, 94", "100, 5, 96"})
    void constructor_shouldReject_whenReceivedTotalDoesNotEqualItemsMinusSellerFee(
            long items, long sellerFee, long received) {
        SellToPrivateStoreResult.Builder builder =
                valid().itemsTotalAdena(items).sellerAppFee(adena(sellerFee)).receivedTotalAdena(received);
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldReject_whenNoSellerFeeButReceivedTotalDiffersFromItems() {
        SellToPrivateStoreResult.Builder builder =
                valid().itemsTotalAdena(0L).sellerAppFee(null).receivedTotalAdena(1L);
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @ParameterizedTest(name = "items={0}, sellerFee={1}")
    @CsvSource({"100, 5", "1000000, 1", "100, 100"})
    void constructor_shouldAccept_whenReceivedTotalEqualsItemsMinusSellerFee(long items, long sellerFee) {
        SellToPrivateStoreResult result = valid().itemsTotalAdena(items)
                .sellerAppFee(adena(sellerFee))
                .receivedTotalAdena(items - sellerFee)
                .build();
        assertEquals(items - sellerFee, result.getReceivedTotalAdena());
    }

    @Test
    void constructor_shouldAccept_whenNoFeeIsTaken() {
        SellToPrivateStoreResult result = valid().sellerAppFee(null)
                .buyerAppFee(null)
                .receivedTotalAdena(100L)
                .build();

        assertEquals(100L, result.getReceivedTotalAdena());
    }

    @Test
    void constructor_shouldReject_whenSellerFeeAboveItemsTotal() {
        SellToPrivateStoreResult.Builder builder =
                valid().sellerAppFee(adena(101L)).receivedTotalAdena(-1L);
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldNotCountBuyerFeeIntoReceivedTotal() {
        SellToPrivateStoreResult result = valid().buyerAppFee(adena(40L)).build();

        assertEquals(adena(40L), result.getBuyerAppFee());
        assertEquals(95L, result.getReceivedTotalAdena());
    }

    @Test
    void getSold_shouldReturnEmptyList_whenBuilderOmits() {
        SellToPrivateStoreResult result = SellToPrivateStoreResult.builder()
                .itemsTotalAdena(0L)
                .receivedTotalAdena(0L)
                .storeClosed(false)
                .mailId(0L)
                .build();

        assertTrue(result.getSold().isEmpty());
    }

    @Test
    void getSold_shouldBeUnmodifiable() {
        SellToPrivateStoreResult result = valid().build();
        List<SoldLine> sold = result.getSold();
        assertThrows(UnsupportedOperationException.class, () -> sold.add(soldLine()));
    }

    @Test
    void toBuilder_shouldRoundtripAllFields() {
        SellToPrivateStoreResult original = valid().storeClosed(true).build();

        SellToPrivateStoreResult copy = original.toBuilder().build();

        assertEquals(original, copy);
        assertNotSame(original, copy);
        assertEquals(100L, original.getItemsTotalAdena());
        assertEquals(adena(5L), original.getSellerAppFee());
        assertEquals(adena(10L), original.getBuyerAppFee());
        assertEquals(42L, original.getMailId());
    }

    @Test
    void gson_shouldWriteFeesAsObjects() {
        SellToPrivateStoreResult original =
                valid().sold(Collections.<SoldLine>emptyList()).build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"itemsTotalAdena\":100,"
                        + "\"sellerAppFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":5},"
                        + "\"receivedTotalAdena\":95,"
                        + "\"buyerAppFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":10},"
                        + "\"sold\":[],\"storeClosed\":false,\"mailId\":42}",
                json);
        assertEquals(original, GSON.fromJson(json, SellToPrivateStoreResult.class));
    }

    @Test
    void isStoreClosed_shouldReflectBuilderValue() {
        SellToPrivateStoreResult result = valid().storeClosed(true).build();
        assertTrue(result.isStoreClosed());
    }
}
