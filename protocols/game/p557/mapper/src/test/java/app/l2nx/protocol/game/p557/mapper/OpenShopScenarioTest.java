/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.INITIATOR;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.ADENA;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.BUY_LIST;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.MULTISELL;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.NPC;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.POTION;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.SWORD;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.answer;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.assertRefused;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.assertSends;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.board;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.buyList;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.chanceMultisell;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.click;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.entry;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.ingredient;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.message;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.multisell;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.npcDialog;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.price;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.product;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.sold;
import static org.assertj.core.api.Assertions.assertThat;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.OpenShopCommand;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.HtmlDialogButton;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopEntrySnapshot;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.ShopProduct;
import app.l2nx.protocol.game.p557.clientpackets.CAction;
import app.l2nx.protocol.game.p557.clientpackets.CPassCmdToServer;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.scenario.OpenShopOutcome;
import app.l2nx.protocol.game.scenario.Step;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OpenShopScenarioTest {
    private static final String PAGE = """
            <html><body><edit var="count" type="number"><button value="Potions" action="bypass -h 1a2f $count">\
            <a action="bypass -h 1a30">Back</a><a action="link help.htm">Help</a></body></html>""";

    private final List<String> asked = new ArrayList<>();

    @Nested
    class Opener {
        @Test
        void start_shouldAskForTheBoardHome_whenThereIsNoNpc() {
            assertSends(scenario(null).start(), new CPassCmdToServer("_bbshome"));
        }

        @Test
        void start_shouldTalkToTheNpc() {
            assertSends(scenario(NPC).start(), new CAction(NPC, 0, 0, 0, false));
        }

        @Test
        void noMoreReplies_shouldEndWithTheDialog_whenThePathIsEmpty() {
            final String actual = dialogOf(answer(started(), npcDialog(PAGE)));

            assertThat(actual).contains("data-click=\"0\"", "data-click=\"1\"").doesNotContain("bypass");
        }

        @Test
        void noMoreReplies_shouldTellWhatEachButtonOpens() {
            final OpenShopScenario scenario = new OpenShopScenario(
                    command(), NPC, bypass -> bypass.equals("1a30") ? HtmlDialogButton.Type.HTML_DIALOG : null);
            scenario.start();

            assertThat(outcomeOf(answer(scenario, npcDialog(PAGE))).buttons())
                    .containsExactly(
                            new HtmlDialogButton(0, "Potions", null),
                            new HtmlDialogButton(1, "Back", HtmlDialogButton.Type.HTML_DIALOG),
                            new HtmlDialogButton(2, "Help", HtmlDialogButton.Type.NOT_ALLOWED));
        }

        @Test
        void noMoreReplies_shouldJoinThePartsOfTheBoardPage() {
            final int cut = PAGE.indexOf("$count");

            final String actual = dialogOf(answer(
                    started(),
                    board("101\b" + PAGE.substring(0, cut)),
                    board("102\b" + PAGE.substring(cut)),
                    board("103\bnull")));

            assertThat(actual).isEqualTo(dialogOf(answer(started(), npcDialog(PAGE))));
        }

        @Test
        void noMoreReplies_shouldRefuse_whenABoardPageIsNotWhole() {
            assertRefused(
                    answer(started(), board("101\b" + PAGE), board("102\bnull")), ShopRefusalReason.WINDOW_CHANGED);
        }

        @Test
        void noMoreReplies_shouldEndWithTheFormOfTheBoard_whenItsFieldsFollow() {
            final String actual =
                    dialogOf(answer(started(), board("1001\b" + PAGE), board("1002\b0 \b0 \bAlice \b"), board(null)));

            assertThat(actual).contains("Potions");
        }
    }

    @Nested
    class Click {
        @Test
        void noMoreReplies_shouldSendTheBypassOfTheClickWithItsInputs() {
            final OpenShopScenario scenario = started(new ShopClick(0, "Potions", Map.of("count", "5")));

            assertSends(answer(scenario, npcDialog(PAGE)), new CPassCmdToServer("1a2f 5"));
            assertThat(asked).containsExactly("1a2f 5");
        }

        @Test
        void noMoreReplies_shouldPlayTheNextClickOnTheNewDialog() {
            final OpenShopScenario scenario = started(click(1, "Back"), click(0, "Scrolls"));
            answer(scenario, npcDialog(PAGE));

            assertSends(
                    answer(scenario, npcDialog("<button value=\"Scrolls\" action=\"bypass -h 2b\">")),
                    new CPassCmdToServer("2b"));
        }

        @Test
        void noMoreReplies_shouldPlayAClickWithoutText_onlyOnAnIcon() {
            final ShopClick icon = new ShopClick(0, null, null);

            assertSends(
                    answer(started(icon), npcDialog("<a action=\"bypass -h 3c\"><img src=\"icon.next\"></a>")),
                    new CPassCmdToServer("3c"));
            assertRefused(
                    answer(started(icon), npcDialog("<a action=\"bypass -h 3c\">Next</a>")),
                    ShopRefusalReason.WINDOW_CHANGED);
        }

        @ParameterizedTest(name = "click {0} {1}, count {2}: {3}")
        @CsvSource({
            "3, Back, , WINDOW_CHANGED",
            "0, Back, 5, WINDOW_CHANGED",
            "2, Help, , ACTION_NOT_ALLOWED",
            "0, Potions, , INPUT_REQUIRED",
            "0, Potions, five, INPUT_INVALID"
        })
        void noMoreReplies_shouldRefuse_whenTheDialogDoesNotTakeTheClick(
                int number, String label, @Nullable String count, ShopRefusalReason expected) {
            final ShopClick click = new ShopClick(number, label, count == null ? null : Map.of("count", count));

            assertRefused(answer(started(click), npcDialog(PAGE)), expected);
            assertThat(asked).isEmpty();
        }

        @Test
        void noMoreReplies_shouldRefuse_whenTheHostDoesNotAllowTheClick() {
            final OpenShopScenario scenario =
                    new OpenShopScenario(command(click(1, "Back")), NPC, bypass -> HtmlDialogButton.Type.NOT_ALLOWED);
            scenario.start();

            assertRefused(answer(scenario, npcDialog(PAGE)), ShopRefusalReason.ACTION_NOT_ALLOWED);
        }

        @Test
        void noMoreReplies_shouldRefuse_whenNothingAnswersTheClick() {
            final OpenShopScenario scenario = started(click(1, "Back"));
            answer(scenario, message(351), npcDialog(PAGE));

            assertRefused(answer(scenario, bytes(new SActionFail(0))), ShopRefusalReason.WINDOW_CHANGED);
        }

        @Test
        void noMoreReplies_shouldNameTheReasonOfTheServer_whenItsMessageAnswersTheClick() {
            final OpenShopScenario scenario = started(click(1, "Back"));
            answer(scenario, npcDialog(PAGE));

            assertRefused(answer(scenario, message(279), message(34)), ShopRefusalReason.NOT_ENOUGH_ITEMS);
        }
    }

    @Nested
    class Shop {
        @Test
        void onPacket_shouldJoinThePagesOfAMultisell() {
            final OpenShopScenario scenario = started();
            assertWaits(scenario.onPacket(npcDialog(PAGE)));
            assertWaits(scenario.onPacket(multisell(1, false, entry(0, product(POTION, 1), ingredient(ADENA, 10)))));
            assertWaits(scenario.onPacket(multisell(2, false, entry(1, product(POTION, 2), ingredient(ADENA, 20)))));

            assertThat(shopOf(
                            scenario.onPacket(multisell(3, true, entry(2, product(POTION, 3), ingredient(ADENA, 30))))))
                    .isEqualTo(new OpenShopOutcome.Shop(
                            ShopType.MULTISELL, MULTISELL, List.of(potions(0, 1), potions(1, 2), potions(2, 3))));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource({"-100, PC_CAFE_POINTS", "-200, CLAN_REPUTATION", "-300, FAME"})
        void onPacket_shouldNameThePoints(int itemId, PointsType expected) {
            final ShopEntrySnapshot actual = shopOf(
                            started().onPacket(multisell(entry(1, product(itemId, 5), ingredient(itemId, 50)))))
                    .entries()
                    .getFirst();

            assertThat(actual.getIngredients()).containsExactly(price(expected, 50));
            assertThat(actual.getProducts()).containsExactly(new ShopProduct(null, expected, 5, null, null));
        }

        @Test
        void onPacket_shouldLeaveOutTheEntriesTheWireCannotCarry() {
            final byte[] list = multisell(
                    entry(1, product(POTION, 1), ingredient(ADENA, 10), ingredient(99_998, 1_000)),
                    entry(2, product(99_999, 1_000), ingredient(ADENA, 10)),
                    entry(3, product(POTION, 1), ingredient(-400, 1)),
                    entry(4, product(POTION, 1), ingredient(ADENA, 0)),
                    entry(5, product(POTION, 1)),
                    entry(6, product(POTION, 1), ingredient(ADENA, 10)));

            assertThat(shopOf(started().onPacket(list)).entries())
                    .extracting(ShopEntrySnapshot::getEntryId)
                    .containsExactly(6L);
        }

        @Test
        void onPacket_shouldKeepTheProductsAChanceListCanGive() {
            final ShopEntrySnapshot actual = shopOf(started()
                            .onPacket(chanceMultisell(entry(
                                    1,
                                    List.of(
                                            product(SWORD, 1).toBuilder()
                                                    .enchantLevel(3)
                                                    .chanceMicroPercent(12_500_000)
                                                    .build(),
                                            product(POTION, 1).toBuilder()
                                                    .chanceMicroPercent(0)
                                                    .build()),
                                    ingredient(SWORD, 1, 2)))))
                    .entries()
                    .getFirst();

            assertThat(actual.getProducts()).containsExactly(new ShopProduct(SWORD, null, 1, 3, 12.5));
            assertThat(actual.getIngredients()).containsExactly(new ShopIngredient(SWORD, null, 1, 2, true));
        }

        @Test
        void onPacket_shouldReadABuyListAsEntriesForAdena() {
            assertThat(shopOf(started().onPacket(buyList(sold(POTION, 0, 110), sold(736, 25, 440), sold(SWORD, 0, 0)))))
                    .isEqualTo(new OpenShopOutcome.Shop(
                            ShopType.BUY_LIST,
                            BUY_LIST,
                            List.of(
                                    new ShopEntrySnapshot(
                                            POTION,
                                            List.of(price(ADENA, 110)),
                                            List.of(new ShopProduct(POTION, null, 1, null, null)),
                                            null),
                                    new ShopEntrySnapshot(
                                            736,
                                            List.of(price(ADENA, 440)),
                                            List.of(new ShopProduct(736, null, 1, null, null)),
                                            25L))));
        }

        @Test
        void onPacket_shouldRefuse_whenAShopOpensBeforeTheLastClick() {
            assertRefused(
                    started(click(1, "Back")).onPacket(buyList(sold(POTION, 0, 110))),
                    ShopRefusalReason.WINDOW_CHANGED);
        }

        @Test
        void onPacket_shouldRefuse_whenTheShopIsUnreadable() {
            final byte[] whole = multisell(entry(1, product(POTION, 1), ingredient(ADENA, 10)));

            assertRefused(started().onPacket(Arrays.copyOf(whole, whole.length - 3)), ShopRefusalReason.WINDOW_CHANGED);
        }

        private static ShopEntrySnapshot potions(int entryId, int count) {
            return new ShopEntrySnapshot(
                    entryId,
                    List.of(price(ADENA, count * 10L)),
                    List.of(new ShopProduct(POTION, null, count, null, null)),
                    null);
        }
    }

    private OpenShopScenario started(ShopClick... path) {
        final OpenShopScenario scenario = scenario(NPC, path);
        scenario.start();
        return scenario;
    }

    private OpenShopScenario scenario(@Nullable Integer npcObjectId, ShopClick... path) {
        return new OpenShopScenario(command(path), npcObjectId, bypass -> {
            asked.add(bypass);
            return null;
        });
    }

    private static OpenShopCommand command(ShopClick... path) {
        return OpenShopCommand.builder()
                .characterId(1)
                .opener(new ShopOpener(ShopOpenerType.NPC, 30_047))
                .path(List.of(path))
                .deadline(Instant.EPOCH)
                .initiator(INITIATOR)
                .build();
    }

    private static String dialogOf(Step<OpenShopOutcome, ShopRefusalReason> step) {
        return outcomeOf(step).html();
    }

    private static OpenShopOutcome.HtmlDialog outcomeOf(Step<OpenShopOutcome, ShopRefusalReason> step) {
        return (OpenShopOutcome.HtmlDialog) ((Step.Done<OpenShopOutcome, ShopRefusalReason>) step).outcome();
    }

    private static OpenShopOutcome.Shop shopOf(Step<OpenShopOutcome, ShopRefusalReason> step) {
        return (OpenShopOutcome.Shop) ((Step.Done<OpenShopOutcome, ShopRefusalReason>) step).outcome();
    }

    private static void assertWaits(Step<?, ?> step) {
        assertThat(step).isEqualTo(new Step.Wait<>());
    }
}
