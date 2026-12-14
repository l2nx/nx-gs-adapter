package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.BoughtLine;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BuyFromPrivateStoreResultTest {

    private static final Gson GSON = new Gson();

    private static BoughtLine boughtLine() {
        return BoughtLine.builder()
                .item(ItemSnapshot.builder().itemId(1L).itemTemplateId(57L).build())
                .count(1L)
                .unitPriceAdena(100L)
                .build();
    }

    private static Fee adena(long count) {
        return Fee.of(57, count);
    }

    private static BuyFromPrivateStoreResult.Builder valid() {
        return BuyFromPrivateStoreResult.builder()
                .itemsTotalAdena(100L)
                .buyerAppFee(adena(5L))
                .sellerAppFee(adena(10L))
                .paidTotalAdena(105L)
                .bought(Collections.singletonList(boughtLine()))
                .storeClosed(false)
                .mailId(42L);
    }

    @ParameterizedTest(name = "items={0}, buyerFee={1}, paid={2}")
    @CsvSource({"100, 5, 104", "100, 5, 106"})
    void constructor_shouldReject_whenPaidTotalDoesNotEqualItemsPlusBuyerFee(long items, long buyerFee, long paid) {
        BuyFromPrivateStoreResult.Builder builder =
                valid().itemsTotalAdena(items).buyerAppFee(adena(buyerFee)).paidTotalAdena(paid);
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldReject_whenNoBuyerFeeButPaidTotalAboveItems() {
        BuyFromPrivateStoreResult.Builder builder =
                valid().itemsTotalAdena(0L).sellerAppFee(null).buyerAppFee(null).paidTotalAdena(1L);
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @ParameterizedTest(name = "items={0}, buyerFee={1}")
    @CsvSource({"100, 5", "1000000, 1"})
    void constructor_shouldAccept_whenPaidTotalEqualsItemsPlusBuyerFee(long items, long buyerFee) {
        BuyFromPrivateStoreResult result = valid().sellerAppFee(null)
                .itemsTotalAdena(items)
                .buyerAppFee(adena(buyerFee))
                .paidTotalAdena(items + buyerFee)
                .build();
        assertEquals(items + buyerFee, result.getPaidTotalAdena());
    }

    @Test
    void constructor_shouldAccept_whenNoFeeIsTaken() {
        BuyFromPrivateStoreResult result = valid().buyerAppFee(null)
                .sellerAppFee(null)
                .paidTotalAdena(100L)
                .build();

        assertEquals(100L, result.getPaidTotalAdena());
    }

    @Test
    void constructor_shouldNotCountSellerFeeIntoPaidTotal() {
        BuyFromPrivateStoreResult result = valid().sellerAppFee(adena(40L)).build();

        assertEquals(adena(40L), result.getSellerAppFee());
        assertEquals(105L, result.getPaidTotalAdena());
    }

    @Test
    void constructor_shouldReject_whenSellerFeeAboveItemsTotal() {
        BuyFromPrivateStoreResult.Builder builder = valid().sellerAppFee(adena(101L));
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldAccept_whenSellerFeeEqualsItemsTotal() {
        assertEquals(adena(100L), valid().sellerAppFee(adena(100L)).build().getSellerAppFee());
    }

    @Test
    void getBought_shouldReturnEmptyList_whenBuilderOmits() {
        BuyFromPrivateStoreResult result = BuyFromPrivateStoreResult.builder()
                .itemsTotalAdena(0L)
                .paidTotalAdena(0L)
                .storeClosed(false)
                .mailId(0L)
                .build();

        assertTrue(result.getBought().isEmpty());
    }

    @Test
    void getBought_shouldBeUnmodifiable() {
        BuyFromPrivateStoreResult result = valid().build();
        List<BoughtLine> bought = result.getBought();
        assertThrows(UnsupportedOperationException.class, () -> bought.add(boughtLine()));
    }

    @Test
    void toBuilder_shouldRoundtripAllFields() {
        BuyFromPrivateStoreResult original = valid().storeClosed(true).build();

        BuyFromPrivateStoreResult copy = original.toBuilder().build();

        assertEquals(original, copy);
        assertNotSame(original, copy);
        assertEquals(100L, original.getItemsTotalAdena());
        assertEquals(adena(5L), original.getBuyerAppFee());
        assertEquals(adena(10L), original.getSellerAppFee());
        assertEquals(42L, original.getMailId());
    }

    @Test
    void gson_shouldWriteFeesAsObjects() {
        BuyFromPrivateStoreResult original =
                valid().bought(Collections.<BoughtLine>emptyList()).build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"itemsTotalAdena\":100,"
                        + "\"buyerAppFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":5},"
                        + "\"sellerAppFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":10},"
                        + "\"paidTotalAdena\":105,\"bought\":[],\"storeClosed\":false,\"mailId\":42}",
                json);
        assertEquals(original, GSON.fromJson(json, BuyFromPrivateStoreResult.class));
    }

    @Test
    void isStoreClosed_shouldReflectBuilderValue() {
        BuyFromPrivateStoreResult result = valid().storeClosed(true).build();
        assertTrue(result.isStoreClosed());
    }
}
