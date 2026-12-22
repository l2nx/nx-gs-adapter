package app.l2nx.gs.adapter.api.kafka.commands.shop;

import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.HtmlDialog;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.HtmlDialogButton;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopEntrySnapshot;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopSnapshot;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class OpenShopCommandTest {

    private static final HtmlDialog BOARD = new HtmlDialog(
            ShopOpenerType.COMMUNITY_BOARD,
            null,
            "en",
            "<button value=\"Potions\" data-click=\"0\">",
            Collections.singletonList(new HtmlDialogButton(0, "Potions", HtmlDialogButton.Type.SHOP)));
    private static final ShopSnapshot MERCHANT =
            new ShopSnapshot(ShopType.BUY_LIST, 3_004_700, 15, Collections.<ShopEntrySnapshot>emptyList());

    private static OpenShopCommand open(List<ShopClick> path) {
        return OpenShopCommand.builder()
                .characterId(268_481_234L)
                .opener(new ShopOpener(ShopOpenerType.NPC, 30_047))
                .path(path)
                .deadline(Instant.parse("2026-12-21T12:00:30Z"))
                .initiator(TestInitiators.USER)
                .build();
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid("NPC opener without its NPC", () -> new ShopOpener(ShopOpenerType.NPC, null)),
                invalid(
                        "Community Board opener with an NPC",
                        () -> new ShopOpener(ShopOpenerType.COMMUNITY_BOARD, 30_047)),
                invalid("item opener", () -> new ShopOpener(ShopOpenerType.ITEM, null)),
                invalid(
                        "blank locale",
                        () -> open(Collections.<ShopClick>emptyList()).toBuilder()
                                .locale(" ")
                                .build()),
                invalid("blank label", () -> new ShopClick(0, " ", null)),
                invalid("path of 9 clicks", () -> open(Collections.nCopies(9, new ShopClick(0, "Back", null)))),
                invalid(
                        "result of a shop with a dialog",
                        () -> new OpenShopResult(OpenShopResult.Type.SHOP, BOARD, MERCHANT)),
                invalid(
                        "result of a dialog without it",
                        () -> new OpenShopResult(OpenShopResult.Type.HTML_DIALOG, null, null)));
    }

    private static Arguments invalid(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(String name, Executable build) {
        assertThrows(IllegalArgumentException.class, build);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            classes = {
                OpenShopCommand.class,
                OpenShopResult.class,
                ShopOpener.class,
                ShopClick.class,
                HtmlDialog.class,
                HtmlDialogButton.class,
                ShopSnapshot.class,
                ShopEntrySnapshot.class
            })
    void equals_shouldFollowTheContract(Class<?> type) {
        EqualsVerifier.forClass(type).verify();
    }
}
