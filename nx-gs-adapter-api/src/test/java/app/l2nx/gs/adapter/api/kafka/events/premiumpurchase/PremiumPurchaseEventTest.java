package app.l2nx.gs.adapter.api.kafka.events.premiumpurchase;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.model.Payment;
import app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.model.PremiumService;
import app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.model.PurchaseItem;
import app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.model.PurchaseService;
import java.util.*;
import org.junit.jupiter.api.Test;

class PremiumPurchaseEventTest {

    @Test
    void getItemsAndServices_shouldReturnEmptyList_whenBuilderOmits() {
        PremiumPurchaseEvent event = PremiumPurchaseEvent.builder()
                .eventId(UUID.randomUUID())
                .characterId(42L)
                .build();

        assertTrue(event.getItems().isEmpty());
        assertTrue(event.getServices().isEmpty());
    }

    @Test
    void getCharacterName_shouldBeNullable() {
        PremiumPurchaseEvent event = PremiumPurchaseEvent.builder()
                .eventId(UUID.randomUUID())
                .characterId(42L)
                .build();

        assertNull(event.getCharacterName());
        assertNull(event.getAccountName());
    }

    @Test
    void constructor_shouldDefensivelyCopyAndFreezeItemsAndServices() {
        List<PurchaseItem> items = new ArrayList<PurchaseItem>();
        items.add(item(1));
        List<PurchaseService> services = new ArrayList<PurchaseService>();
        services.add(service(PremiumService.NOBLESSE.key()));

        PremiumPurchaseEvent event = PremiumPurchaseEvent.builder()
                .eventId(UUID.randomUUID())
                .characterId(42L)
                .items(items)
                .services(services)
                .build();

        items.add(item(2));
        services.add(service(PremiumService.SUBCLASS.key()));

        assertEquals(1, event.getItems().size());
        assertEquals(1, event.getServices().size());
        assertThrows(UnsupportedOperationException.class, () -> event.getItems().add(null));
        assertThrows(
                UnsupportedOperationException.class, () -> event.getServices().add(null));
    }

    @Test
    void toBuilder_shouldRoundtripAllFields() {
        Map<String, String> serviceParams = new HashMap<String, String>();
        serviceParams.put("rgb", "0xFFCC00");
        UUID eventId = UUID.randomUUID();
        PurchaseItem item = PurchaseItem.builder()
                .itemId(9627)
                .qty(1)
                .params(Collections.singletonMap("enchant", "3"))
                .payments(Collections.singletonList(
                        Payment.builder().currencyItemId(4037).qty(20).build()))
                .build();
        PurchaseService service = PurchaseService.builder()
                .code(PremiumService.NAME_COLOR_CHANGE.key())
                .params(serviceParams)
                .payments(Collections.singletonList(
                        Payment.builder().currencyItemId(4037).qty(50).build()))
                .build();

        PremiumPurchaseEvent original = PremiumPurchaseEvent.builder()
                .eventId(eventId)
                .characterId(268437521L)
                .characterName("Hisho")
                .accountName("shanon")
                .items(Collections.singletonList(item))
                .services(Collections.singletonList(service))
                .metadata(Collections.singletonMap("k", "v"))
                .build();

        PremiumPurchaseEvent copy = original.toBuilder().build();

        assertEquals(original, copy);
        assertEquals(eventId, copy.getEventId());
        assertEquals(268437521L, copy.getCharacterId());
        assertEquals("Hisho", copy.getCharacterName());
        assertEquals("shanon", copy.getAccountName());
        assertEquals(Collections.singletonList(item), copy.getItems());
        assertEquals(Collections.singletonList(service), copy.getServices());
        assertEquals(Collections.singletonMap("k", "v"), copy.getMetadata());
        assertEquals(9627, item.getItemId());
        assertEquals(1, item.getQty());
        assertEquals(PremiumService.NAME_COLOR_CHANGE, PremiumService.fromToken(service.getCode()));
        assertEquals(Collections.singletonMap("enchant", "3"), item.getParams());
        assertEquals(
                Collections.singletonList(
                        Payment.builder().currencyItemId(4037).qty(20).build()),
                item.getPayments());
        assertEquals(Collections.singletonMap("rgb", "0xFFCC00"), service.getParams());
        assertEquals(
                Collections.singletonList(
                        Payment.builder().currencyItemId(4037).qty(50).build()),
                service.getPayments());
    }

    @Test
    void purchaseItem_getParams_shouldBeEmpty_whenNull() {
        PurchaseItem item = PurchaseItem.builder()
                .itemId(1)
                .qty(1)
                .payments(Collections.singletonList(
                        Payment.builder().currencyItemId(57).qty(100).build()))
                .build();

        assertTrue(item.getParams().isEmpty());
    }

    @Test
    void purchaseService_getParams_shouldBeEmpty_whenNull() {
        PurchaseService service = PurchaseService.builder()
                .code(PremiumService.NOBLESSE.key())
                .payments(Collections.singletonList(
                        Payment.builder().currencyItemId(4037).qty(50).build()))
                .build();

        assertTrue(service.getParams().isEmpty());
    }

    @Test
    void payment_equals_shouldDistinguishCurrencyItemId() {
        Payment a = Payment.builder().currencyItemId(57).qty(100).build();
        Payment b = Payment.builder().currencyItemId(4037).qty(100).build();

        assertEquals(a, a.toBuilder().build());
        assertThrows(AssertionError.class, () -> assertEquals(a, b));
        assertEquals(57, a.getCurrencyItemId());
        assertEquals(100, a.getQty());
    }

    @Test
    void premiumService_shouldMatchWireCodes() {
        assertEquals("noblesse", PremiumService.NOBLESSE.key());
        assertEquals("subclass", PremiumService.SUBCLASS.key());
        assertEquals("sex_change", PremiumService.SEX_CHANGE.key());
        assertEquals("name_change", PremiumService.NAME_CHANGE.key());
        assertEquals("name_color_change", PremiumService.NAME_COLOR_CHANGE.key());
        assertEquals("title_color_change", PremiumService.TITLE_COLOR_CHANGE.key());
        assertEquals("hero_temporary", PremiumService.HERO_TEMPORARY.key());
        assertEquals("clan_lvl_up", PremiumService.CLAN_LVL_UP.key());
        assertEquals("clan_skill_buy", PremiumService.CLAN_SKILL_BUY.key());
        assertEquals("clan_rep_buy", PremiumService.CLAN_REP_BUY.key());
        assertEquals("clan_fame_buy", PremiumService.CLAN_FAME_BUY.key());
        assertEquals("clan_create_penalty_remove", PremiumService.CLAN_CREATE_PENALTY_REMOVE.key());
        assertEquals("clan_join_penalty_remove", PremiumService.CLAN_JOIN_PENALTY_REMOVE.key());
        assertEquals("clan_invite_penalty_remove", PremiumService.CLAN_INVITE_PENALTY_REMOVE.key());
        assertEquals("ally_penalty_remove", PremiumService.ALLY_PENALTY_REMOVE.key());
        assertEquals("level_up", PremiumService.LEVEL_UP.key());
        assertEquals("level_down", PremiumService.LEVEL_DOWN.key());
        assertEquals("reputation_recover", PremiumService.REPUTATION_RECOVER.key());
        assertEquals("pk_recover", PremiumService.PK_RECOVER.key());
        assertEquals("vitality_recover", PremiumService.VITALITY_RECOVER.key());
        assertEquals("augmentation", PremiumService.AUGMENTATION.key());
        assertEquals("olympiad_pts_buy", PremiumService.OLYMPIAD_PTS_BUY.key());
        assertEquals("soul_cloak_transfer", PremiumService.SOUL_CLOAK_TRANSFER.key());
        assertEquals("premium_account_1h", PremiumService.PREMIUM_ACCOUNT_1H.key());
        assertEquals("premium_account_4h", PremiumService.PREMIUM_ACCOUNT_4H.key());
        assertEquals("premium_account_1d", PremiumService.PREMIUM_ACCOUNT_1D.key());
        assertEquals("premium_account_7d", PremiumService.PREMIUM_ACCOUNT_7D.key());
        assertEquals("premium_account_30d", PremiumService.PREMIUM_ACCOUNT_30D.key());
    }

    @Test
    void premiumService_fromToken_shouldReadEveryWireCodeAndNullForAPrivateOne() {
        for (PremiumService service : PremiumService.values()) {
            assertEquals(service, PremiumService.fromToken(service.key()));
        }
        assertNull(PremiumService.fromToken("myhost:my_custom_service"));
        assertNull(PremiumService.fromToken("karma_recover"));
        assertNull(PremiumService.fromToken(null));
    }

    private static PurchaseItem item(int itemId) {
        return PurchaseItem.builder()
                .itemId(itemId)
                .qty(1)
                .payments(Collections.singletonList(
                        Payment.builder().currencyItemId(57).qty(100).build()))
                .build();
    }

    private static PurchaseService service(String code) {
        return PurchaseService.builder()
                .code(code)
                .payments(Collections.singletonList(
                        Payment.builder().currencyItemId(4037).qty(50).build()))
                .build();
    }
}
