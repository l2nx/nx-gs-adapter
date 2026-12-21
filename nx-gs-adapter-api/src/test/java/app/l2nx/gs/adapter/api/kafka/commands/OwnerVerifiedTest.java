package app.l2nx.gs.adapter.api.kafka.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassTier;
import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.character.autohunt.StartAutoHuntCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.autohunt.StopAutoHuntCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.autohunt.UpdateAutoHuntSettingsCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change.ChangeCharacterClassCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.revive.ReviveCharacterCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.revive.model.RestartPoint;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.CancelTeleportCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.TeleportCharacterCommand;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model.TeleportDestination;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model.TeleportDestinationType;
import app.l2nx.gs.adapter.api.kafka.commands.chat.SendChatMessageCommand;
import app.l2nx.gs.adapter.api.kafka.commands.chat.model.ChatAudience;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.CheckEnchantItemAttributeCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.EnchantItemAttributeCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.ApplyItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.CheckRollItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.RollItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.CheckEnchantItemCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.EnchantItemCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.use.SetItemEquippedCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.use.UseItemCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.AcceptMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.CancelMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.ReturnMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.SendPlayerMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.offline.fishing.CheckOfflineFishingCommand;
import app.l2nx.gs.adapter.api.kafka.commands.offline.fishing.StartOfflineFishingCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.BuyFromPrivateStoreCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.SellToPrivateStoreCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.StartPrivateStoreBuyCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.StartPrivateStorePackageSellCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.StartPrivateStoreSellCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.StopPrivateStoreCommand;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.BuyLine;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.SellLine;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.WantedLine;
import app.l2nx.gs.adapter.api.kafka.commands.shop.BuyFromShopCommand;
import app.l2nx.gs.adapter.api.kafka.commands.shop.OpenShopCommand;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.AutoHuntDbDtoTest;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OwnerVerifiedTest {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static Stream<Arguments> verifiedCommands() {
        SellLine sell = new SellLine(1, 1L, 10L);
        BuyLine buy = BuyLine.builder()
                .item(ItemSnapshot.builder().itemId(1L).itemTemplateId(57L).build())
                .count(1L)
                .unitPriceAdena(100L)
                .build();
        return Stream.of(
                Arguments.of(new StopPrivateStoreCommand(1, true, null, TestInitiators.USER)),
                Arguments.of(new StartPrivateStoreSellCommand(
                        1,
                        "t",
                        Collections.singletonList(sell),
                        null,
                        null,
                        true,
                        null,
                        UUID.randomUUID(),
                        TestInitiators.USER)),
                Arguments.of(new StartPrivateStorePackageSellCommand(
                        1,
                        "t",
                        Collections.singletonList(sell),
                        null,
                        null,
                        true,
                        null,
                        UUID.randomUUID(),
                        TestInitiators.USER)),
                Arguments.of(new StartPrivateStoreBuyCommand(
                        1,
                        "t",
                        Collections.singletonList(new WantedLine(57L, 1L, 10L)),
                        5,
                        null,
                        true,
                        null,
                        UUID.randomUUID(),
                        TestInitiators.USER)),
                Arguments.of(new BuyFromPrivateStoreCommand(
                        1,
                        2,
                        Collections.singletonList(buy),
                        5,
                        Instant.parse("2026-08-11T12:00:00Z"),
                        "Courier",
                        "Subject",
                        "Body",
                        true,
                        TestInitiators.USER)),
                Arguments.of(new SellToPrivateStoreCommand(
                        1,
                        2,
                        Collections.singletonList(sell),
                        5,
                        Instant.parse("2026-08-11T12:00:00Z"),
                        "Courier",
                        "Subject",
                        "Body",
                        true,
                        TestInitiators.USER)),
                Arguments.of(new SendChatMessageCommand(
                        UUID.randomUUID(),
                        "CLAN",
                        ChatAudience.CLAN.name(),
                        7L,
                        100L,
                        null,
                        "APP",
                        "hello",
                        null,
                        true,
                        TestInitiators.USER,
                        null)),
                Arguments.of(new SendPlayerMailCommand(
                        1L,
                        "Olya",
                        2L,
                        "title",
                        null,
                        null,
                        null,
                        null,
                        true,
                        Instant.parse("2026-08-11T12:00:00Z"),
                        UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001"),
                        TestInitiators.USER)),
                Arguments.of(new AcceptMailCommand(
                        1L,
                        new MailRef(10L, Instant.parse("2026-08-26T12:00:00Z")),
                        null,
                        null,
                        true,
                        Instant.parse("2026-08-11T12:00:00Z"),
                        UUID.fromString("5b1f3c2e-0000-4000-8000-000000000002"),
                        TestInitiators.USER)),
                Arguments.of(new ReturnMailCommand(
                        1L,
                        new MailRef(10L, Instant.parse("2026-08-26T12:00:00Z")),
                        true,
                        Instant.parse("2026-08-11T12:00:00Z"),
                        UUID.fromString("5b1f3c2e-0000-4000-8000-000000000003"),
                        TestInitiators.USER)),
                Arguments.of(new CancelMailCommand(
                        1L,
                        new MailRef(10L, Instant.parse("2026-08-26T12:00:00Z")),
                        true,
                        Instant.parse("2026-08-11T12:00:00Z"),
                        UUID.fromString("5b1f3c2e-0000-4000-8000-000000000004"),
                        TestInitiators.USER)),
                Arguments.of(ReviveCharacterCommand.builder()
                        .characterId(5)
                        .restartPoint(RestartPoint.TOWN)
                        .disconnectClient(true)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-10-25T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000011"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(ChangeCharacterClassCommand.builder()
                        .characterId(5)
                        .clazz(new CharacterClassRef(CharacterClass.SPELLSINGER, CharacterClassTier.SECOND))
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-11-29T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000021"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(TeleportCharacterCommand.builder()
                        .characterId(5)
                        .destination(TeleportDestination.builder()
                                .type(TeleportDestinationType.BOOKMARK)
                                .bookmarkId(3)
                                .build())
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-08T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000031"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(CancelTeleportCommand.builder()
                        .characterId(5)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-08T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000032"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(StartAutoHuntCommand.builder()
                        .characterId(5)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-09T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000041"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(StopAutoHuntCommand.builder()
                        .characterId(5)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-09T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000042"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(UpdateAutoHuntSettingsCommand.builder()
                        .characterId(5)
                        .settings(AutoHuntDbDtoTest.core().build())
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-09T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000043"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(EnchantItemCommand.builder()
                        .characterId(5)
                        .itemId(10)
                        .itemTemplateId(81)
                        .expectedEnchantLevel(3)
                        .scrollItemId(11)
                        .scrollItemTemplateId(959)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-10T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000051"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(CheckEnchantItemCommand.builder()
                        .characterId(5)
                        .scrollItemId(11)
                        .scrollItemTemplateId(959)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-10T12:00:30Z"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(EnchantItemAttributeCommand.builder()
                        .characterId(5)
                        .itemId(10)
                        .itemTemplateId(81)
                        .stoneItemId(12)
                        .stoneItemTemplateId(9546)
                        .count(10)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-12T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000061"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(CheckEnchantItemAttributeCommand.builder()
                        .characterId(5)
                        .stoneItemId(12L)
                        .stoneItemTemplateId(9546L)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-12T12:00:30Z"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(RollItemAugmentationCommand.builder()
                        .characterId(5)
                        .itemId(10)
                        .itemTemplateId(81)
                        .lifeStoneItemId(12)
                        .lifeStoneItemTemplateId(8762)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-17T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000071"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(CheckRollItemAugmentationCommand.builder()
                        .characterId(5)
                        .itemId(10L)
                        .itemTemplateId(81L)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-17T12:00:30Z"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(ApplyItemAugmentationCommand.builder()
                        .characterId(5)
                        .itemId(10)
                        .itemTemplateId(81)
                        .candidate(new ItemAugmentation(16002, null))
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-17T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000072"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(SetItemEquippedCommand.builder()
                        .characterId(5)
                        .itemId(10)
                        .itemTemplateId(81)
                        .equipped(true)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-20T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000081"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(UseItemCommand.builder()
                        .characterId(5)
                        .itemId(10)
                        .itemTemplateId(81)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-20T12:00:30Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000082"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(StartOfflineFishingCommand.builder()
                        .characterId(5)
                        .durationMs(3_600_000L)
                        .rodItemId(100)
                        .baitItemId(200)
                        .fishingShotItemId(300)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-10-15T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(CheckOfflineFishingCommand.builder()
                        .characterId(5)
                        .durationMs(3_600_000L)
                        .rodItemId(100)
                        .baitItemId(200)
                        .fishingShotItemId(300)
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-10-15T12:00:00Z"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(OpenShopCommand.builder()
                        .characterId(5L)
                        .locale("ru")
                        .opener(new ShopOpener(ShopOpenerType.NPC, 30047))
                        .path(Arrays.asList(
                                new ShopClick(0, null, null),
                                new ShopClick(3, "Potions", Collections.singletonMap("count", "10"))))
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-21T12:00:00Z"))
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(BuyFromShopCommand.builder()
                        .characterId(5L)
                        .locale("ru")
                        .opener(new ShopOpener(ShopOpenerType.COMMUNITY_BOARD, null))
                        .path(Collections.singletonList(new ShopClick(3, "Potions", null)))
                        .shopType(ShopType.MULTISELL)
                        .shopId(1_001)
                        .entryId(0L)
                        .amount(2L)
                        .expectedIngredients(Arrays.asList(
                                new ShopIngredient(57, null, 100L, null, true),
                                new ShopIngredient(null, PointsType.PC_CAFE_POINTS, 5L, null, true)))
                        .ownerVerified(true)
                        .deadline(Instant.parse("2026-12-14T12:00:00Z"))
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000002"))
                        .initiator(TestInitiators.USER)
                        .build()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("verifiedCommands")
    void gsonRoundTrip_shouldKeepOwnerVerified_whenTrue(Object command) {
        Object copy = GSON.fromJson(GSON.toJson(command), command.getClass());

        assertEquals(command, copy);
        assertTrue(assertInstanceOf(OwnerVerified.class, copy).isOwnerVerified());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("verifiedCommands")
    void gsonDeserialize_shouldYieldNotVerified_whenFieldAbsent(Object command) {
        JsonObject json = GSON.toJsonTree(command).getAsJsonObject();
        json.remove("ownerVerified");

        Object copy = GSON.fromJson(json, command.getClass());

        assertFalse(assertInstanceOf(OwnerVerified.class, copy).isOwnerVerified());
    }

    private static Stream<Arguments> commandsBuiltWithoutOwnerVerified() {
        return Stream.of(
                Arguments.of(StopPrivateStoreCommand.builder()
                        .characterId(1)
                        .initiator(TestInitiators.USER)
                        .build()),
                Arguments.of(SendPlayerMailCommand.builder()
                        .characterId(1L)
                        .receiverName("Olya")
                        .title("Hello")
                        .idempotencyKey(UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001"))
                        .deadline(Instant.parse("2026-08-11T12:00:00Z"))
                        .initiator(TestInitiators.USER)
                        .build()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("commandsBuiltWithoutOwnerVerified")
    void builder_shouldDefaultToNotVerified(OwnerVerified command) {
        assertFalse(command.isOwnerVerified());
    }
}
