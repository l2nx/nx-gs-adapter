/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557;

import static app.l2nx.protocol.codec.test.GoldenBytes.bytes;
import static app.l2nx.protocol.codec.test.GoldenBytes.pattern;
import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static org.assertj.core.api.Assertions.assertThat;

import app.l2nx.protocol.game.p557.clientpackets.CAppearing;
import app.l2nx.protocol.game.p557.clientpackets.CCharacterSelect;
import app.l2nx.protocol.game.p557.clientpackets.CEnterWorld;
import app.l2nx.protocol.game.p557.clientpackets.CExAdenlabBossInfo;
import app.l2nx.protocol.game.p557.clientpackets.CExAdenlabTranscendProb;
import app.l2nx.protocol.game.p557.clientpackets.CExAutoSoulshot;
import app.l2nx.protocol.game.p557.clientpackets.CExAutoplaySetting;
import app.l2nx.protocol.game.p557.clientpackets.CExBrVersion;
import app.l2nx.protocol.game.p557.clientpackets.CExBrVipProductListReq;
import app.l2nx.protocol.game.p557.clientpackets.CExCraftSlotProbList;
import app.l2nx.protocol.game.p557.clientpackets.CExLoadUiSetting;
import app.l2nx.protocol.game.p557.clientpackets.CExPostItemFee;
import app.l2nx.protocol.game.p557.clientpackets.CExReqManorList;
import app.l2nx.protocol.game.p557.clientpackets.CExRequestClassChangeVerifying;
import app.l2nx.protocol.game.p557.clientpackets.CExRequestLuckyGameInfo;
import app.l2nx.protocol.game.p557.clientpackets.CExSelectedQuestZoneid;
import app.l2nx.protocol.game.p557.clientpackets.CExTeleportUi;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed2F5;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed312;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed319;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed329;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed32D;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed32F;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed331;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed333;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed335;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed337;
import app.l2nx.protocol.game.p557.clientpackets.CExUnnamed348;
import app.l2nx.protocol.game.p557.clientpackets.CExUserBanInfo;
import app.l2nx.protocol.game.p557.clientpackets.CExUserHardwareInfo;
import app.l2nx.protocol.game.p557.clientpackets.CGameguardReply;
import app.l2nx.protocol.game.p557.clientpackets.CLogin;
import app.l2nx.protocol.game.p557.clientpackets.CLogout;
import app.l2nx.protocol.game.p557.clientpackets.CNetPing;
import app.l2nx.protocol.game.p557.clientpackets.CPledgeCrest;
import app.l2nx.protocol.game.p557.clientpackets.CPledgeInfo;
import app.l2nx.protocol.game.p557.clientpackets.CRequestSkillCoolTime;
import app.l2nx.protocol.game.p557.clientpackets.CRestartPoint;
import app.l2nx.protocol.game.p557.clientpackets.CVersion;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import app.l2nx.protocol.game.p557.serverpackets.SAttack;
import app.l2nx.protocol.game.p557.serverpackets.SCharacterSelected;
import app.l2nx.protocol.game.p557.serverpackets.SCharacterSelectionInfo;
import app.l2nx.protocol.game.p557.serverpackets.SDie;
import app.l2nx.protocol.game.p557.serverpackets.SExAutoSoulshot;
import app.l2nx.protocol.game.p557.serverpackets.SExCharInfo;
import app.l2nx.protocol.game.p557.serverpackets.SExItemScore;
import app.l2nx.protocol.game.p557.serverpackets.SLogoutOk;
import app.l2nx.protocol.game.p557.serverpackets.SMagicSkillLaunched;
import app.l2nx.protocol.game.p557.serverpackets.SNetPing;
import app.l2nx.protocol.game.p557.serverpackets.SNpcInfo;
import app.l2nx.protocol.game.p557.serverpackets.SPledgeInfo;
import app.l2nx.protocol.game.p557.serverpackets.SRevive;
import app.l2nx.protocol.game.p557.serverpackets.SServerClose;
import app.l2nx.protocol.game.p557.serverpackets.SServerCloseSocket;
import app.l2nx.protocol.game.p557.serverpackets.SStatusUpdate;
import app.l2nx.protocol.game.p557.serverpackets.STeleportToLocation;
import app.l2nx.protocol.game.p557.serverpackets.SUserInfo;
import app.l2nx.protocol.game.p557.serverpackets.SVersionCheck;
import io.netty.buffer.ByteBuf;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * One row of {@code golden-packets.csv} per packet: the opcode and body bytes of its frame and, under the same name,
 * the record they must read to and be written from.
 */
class GoldenPacketsTest {
    private enum Direction {
        SERVER,
        CLIENT
    }

    private record Golden(Object packet, Function<ByteBuf, ?> reader) {}

    private record Row(String name, Direction direction, String opcode, String body) {}

    @ParameterizedTest(name = "{0} ({1})")
    @MethodSource("rows")
    void packet_shouldReadFromItsBodyAndWriteItsFrame(
            String name, Direction direction, String opcode, String body, Golden golden) {
        assertThat(read(body, golden.reader())).isEqualTo(golden.packet());
        assertThat(written(writer(direction, golden.packet()))).isEqualTo(opcode + body);
    }

    private static Consumer<ByteBuf> writer(Direction direction, Object packet) {
        return switch (direction) {
            case SERVER -> ((GameServerPacket) packet)::write;
            case CLIENT -> ((GameClientPacket) packet)::encode;
        };
    }

    static Stream<Arguments> rows() {
        final Map<String, Golden> goldens = goldens();
        final List<Arguments> arguments = new ArrayList<>();
        for (Row row : load()) {
            final Golden golden = goldens.remove(row.direction() + " " + row.name());
            if (golden == null) {
                throw new IllegalStateException("No record for the row " + row);
            }
            arguments.add(Arguments.of(row.name(), row.direction(), row.opcode(), row.body(), golden));
        }
        if (!goldens.isEmpty()) {
            throw new IllegalStateException("No row for the records " + goldens.keySet());
        }
        return arguments.stream();
    }

    private static List<Row> load() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                GoldenPacketsTest.class.getResourceAsStream("golden-packets.csv"), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .map(line -> line.split(",", -1))
                    .map(cells -> new Row(cells[0], Direction.valueOf(cells[1]), cells[2], cells[3]))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Golden> goldens() {
        final Map<String, Golden> goldens = new HashMap<>();
        server(goldens, "SAttack", ATTACK, SAttack::read);
        server(goldens, "SAttackTwoHitsFromReferenceLayout", ATTACK_TWO_HITS, SAttack::read);
        server(goldens, "SCharacterSelected", CHAR_SELECTED, SCharacterSelected::read);
        server(goldens, "SCharacterSelectionInfo", CHAR_SELECTION_INFO, SCharacterSelectionInfo::read);
        server(goldens, "SDie", DIE, SDie::read);
        server(
                goldens,
                "SExAutoSoulshot",
                SExAutoSoulshot.builder().itemId(91930).state(3).type(1).build(),
                SExAutoSoulshot::read);
        server(goldens, "SExCharInfo", EX_CHAR_INFO, SExCharInfo::read);
        server(goldens, "SExItemScore", EX_ITEM_SCORE, SExItemScore::read);
        server(goldens, "SVersionCheck", KEY, SVersionCheck::read);
        server(goldens, "SVersionCheckRefused", SVersionCheck.REFUSED, SVersionCheck::read);
        server(goldens, "SLogoutOk", SLogoutOk.INSTANCE, SLogoutOk::read);
        server(goldens, "SMagicSkillLaunched", MAGIC_SKILL_LAUNCHED, SMagicSkillLaunched::read);
        server(goldens, "SNetPing", new SNetPing(0x1234), SNetPing::read);
        server(goldens, "SNpcInfo", NPC_INFO, SNpcInfo::read);
        server(goldens, "SNpcInfoEmptyName", NPC_INFO_EMPTY_NAME, SNpcInfo::read);
        server(goldens, "SNpcInfoEquippedWithTitle", NPC_INFO_EQUIPPED_WITH_TITLE, SNpcInfo::read);
        server(goldens, "SNpcInfoEveryComponentFromReferenceLayout", NPC_INFO_EVERY_COMPONENT, SNpcInfo::read);
        server(goldens, "SNpcInfoSummonInClan", NPC_INFO_SUMMON_IN_CLAN, SNpcInfo::read);
        server(goldens, "SNpcInfoWithoutVisualState", NPC_INFO_WITHOUT_VISUAL_STATE, SNpcInfo::read);
        server(goldens, "SPledgeInfo", PLEDGE_INFO, SPledgeInfo::read);
        server(goldens, "SRevive", new SRevive(0x10000001), SRevive::read);
        server(goldens, "SServerClose", SServerClose.INSTANCE, SServerClose::read);
        server(goldens, "SServerCloseSocket", SServerCloseSocket.INSTANCE, SServerCloseSocket::read);
        server(goldens, "SStatusUpdate", STATUS_UPDATE, SStatusUpdate::read);
        server(goldens, "STeleportToLocation", TELEPORT, STeleportToLocation::read);
        server(goldens, "SUserInfo", USER_INFO, SUserInfo::read);
        server(goldens, "SUserInfoPartial", USER_INFO_PARTIAL, SUserInfo::read);

        client(goldens, "CAppearing", CAppearing.INSTANCE, CAppearing::decode);
        client(goldens, "CLogin", AUTH_LOGIN, CLogin::decode);
        client(goldens, "CCharacterSelect", new CCharacterSelect(2), CCharacterSelect::decode);
        client(goldens, "CEnterWorld", ENTER_WORLD, CEnterWorld::decode);
        client(goldens, "CExAutoplaySetting", AUTO_PLAY, CExAutoplaySetting::decode);
        client(goldens, "CExBrVipProductListReq", CExBrVipProductListReq.INSTANCE, CExBrVipProductListReq::decode);
        client(
                goldens,
                "CExRequestClassChangeVerifying",
                new CExRequestClassChangeVerifying(193),
                CExRequestClassChangeVerifying::decode);
        client(goldens, "CExSelectedQuestZoneid", new CExSelectedQuestZoneid(-1), CExSelectedQuestZoneid::decode);
        client(goldens, "CExUnnamed2F5", new CExUnnamed2F5(7), CExUnnamed2F5::decode);
        client(goldens, "CExUnnamed312", CExUnnamed312.INSTANCE, CExUnnamed312::decode);
        client(goldens, "CExUnnamed319", CExUnnamed319.INSTANCE, CExUnnamed319::decode);
        client(goldens, "CExUnnamed329", CExUnnamed329.INSTANCE, CExUnnamed329::decode);
        client(goldens, "CExUnnamed32D", CExUnnamed32D.INSTANCE, CExUnnamed32D::decode);
        client(goldens, "CExUnnamed32F", CExUnnamed32F.INSTANCE, CExUnnamed32F::decode);
        client(goldens, "CExUnnamed331", new CExUnnamed331(1), CExUnnamed331::decode);
        client(
                goldens,
                "CExUnnamed333",
                CExUnnamed333.builder().unknown1(4).unknown2(5).build(),
                CExUnnamed333::decode);
        client(goldens, "CExUnnamed335", new CExUnnamed335(2), CExUnnamed335::decode);
        client(goldens, "CExUnnamed337", new CExUnnamed337(3), CExUnnamed337::decode);
        client(goldens, "CExUnnamed348", CExUnnamed348.INSTANCE, CExUnnamed348::decode);
        client(
                goldens,
                "CGameguardReply",
                new CGameguardReply(pattern(CGameguardReply.REPLY_BYTES, 21)),
                CGameguardReply::decode);
        client(goldens, "CLogout", CLogout.INSTANCE, CLogout::decode);
        client(
                goldens,
                "CNetPing",
                CNetPing.builder().token(0x1234).unknown1(7).unknown2(9).build(),
                CNetPing::decode);
        client(goldens, "CVersion", PROTOCOL_VERSION, CVersion::decode);
        client(
                goldens,
                "CVersionOnly",
                CVersion.builder().version(557).aacBlock(new byte[0]).build(),
                CVersion::decode);
        client(goldens, "CExAdenlabBossInfo", new CExAdenlabBossInfo(1), CExAdenlabBossInfo::decode);
        client(goldens, "CExAdenlabTranscendProb", new CExAdenlabTranscendProb(2), CExAdenlabTranscendProb::decode);
        client(
                goldens,
                "CExAutoSoulshot",
                CExAutoSoulshot.builder().itemId(5789).enable(true).type(2).build(),
                CExAutoSoulshot::decode);
        client(goldens, "CExBrVersion", new CExBrVersion(3), CExBrVersion::decode);
        client(goldens, "CExCraftSlotProbList", new CExCraftSlotProbList(3), CExCraftSlotProbList::decode);
        client(goldens, "CExTeleportUi", CExTeleportUi.INSTANCE, CExTeleportUi::decode);
        client(goldens, "CExUserHardwareInfo", HARDWARE_INFO, CExUserHardwareInfo::decode);
        client(goldens, "CExLoadUiSetting", CExLoadUiSetting.INSTANCE, CExLoadUiSetting::decode);
        client(goldens, "CExReqManorList", CExReqManorList.INSTANCE, CExReqManorList::decode);
        client(
                goldens,
                "CPledgeCrest",
                CPledgeCrest.builder().clanId(0x10000010).crestId(0x2001).build(),
                CPledgeCrest::decode);
        client(goldens, "CPledgeInfo", new CPledgeInfo(0x10000010), CPledgeInfo::decode);
        client(goldens, "CExPostItemFee", new CExPostItemFee(List.of()), CExPostItemFee::decode);
        client(
                goldens,
                "CExPostItemFeeItems",
                new CExPostItemFee(List.of(
                        new CExPostItemFee.Item(0x10000100, 1L), new CExPostItemFee.Item(0x10000101, 5_000_000_000L))),
                CExPostItemFee::decode);
        client(goldens, "CRestartPoint", new CRestartPoint(CRestartPoint.TOWN), CRestartPoint::decode);
        client(goldens, "CRequestSkillCoolTime", CRequestSkillCoolTime.INSTANCE, CRequestSkillCoolTime::decode);
        client(goldens, "CExUserBanInfo", new CExUserBanInfo(12345), CExUserBanInfo::decode);
        client(goldens, "CExRequestLuckyGameInfo", CExRequestLuckyGameInfo.INSTANCE, CExRequestLuckyGameInfo::decode);
        return goldens;
    }

    private static void server(
            Map<String, Golden> goldens, String name, GameServerPacket packet, Function<ByteBuf, ?> reader) {
        goldens.put(Direction.SERVER + " " + name, new Golden(packet, reader));
    }

    private static void client(
            Map<String, Golden> goldens, String name, GameClientPacket packet, Function<ByteBuf, ?> reader) {
        goldens.put(Direction.CLIENT + " " + name, new Golden(packet, reader));
    }

    private static final SAttack ATTACK = SAttack.builder()
            .attackerId(0x10000101)
            .soulshotVisualSubstitute(0)
            .hits(List.of(SAttack.Hit.builder()
                    .targetId(0x10000002)
                    .damage(0)
                    .flags(SAttack.Hit.MISSED)
                    .grade(1)
                    .build()))
            .x(67369)
            .y(110211)
            .z(-3710)
            .targetX(67440)
            .targetY(110215)
            .targetZ(-3710)
            .build();

    private static final SAttack ATTACK_TWO_HITS = SAttack.builder()
            .attackerId(0x10000101)
            .soulshotVisualSubstitute(1)
            .hits(List.of(
                    SAttack.Hit.builder()
                            .targetId(0x10000002)
                            .damage(120)
                            .flags(SAttack.Hit.SHOT_USED)
                            .grade(2)
                            .build(),
                    SAttack.Hit.builder()
                            .targetId(0x10000003)
                            .damage(95)
                            .flags(SAttack.Hit.CRITICAL | SAttack.Hit.SHOT_USED)
                            .grade(2)
                            .build()))
            .x(-71338)
            .y(258271)
            .z(-3104)
            .targetX(-71300)
            .targetY(258300)
            .targetZ(-3104)
            .build();

    private static final SCharacterSelected CHAR_SELECTED = SCharacterSelected.builder()
            .name("Alice")
            .objectId(0x10000001)
            .title("Hunter")
            .playOk1(7)
            .clanId(0)
            .sex(1)
            .race(5)
            .classId(193)
            .x(-71338)
            .y(258271)
            .z(-3104)
            .currentHp(80.5)
            .currentMp(30.25)
            .sp(1234L)
            .exp(836_000L)
            .level(20)
            .build();

    private static final SCharacterSelectionInfo CHAR_SELECTION_INFO = SCharacterSelectionInfo.builder()
            .maxCharacters(7)
            .creationBlocked(false)
            .slots(List.of(slot("Alice", 0x10000001, true), slot("Bob", 0x10000002, false)))
            .build();

    private static final SDie DIE = SDie.builder()
            .objectId(0x10000001)
            .restartPoints(SDie.TOWN | SDie.IN_PLACE)
            .sweepable(true)
            .featherDelay(60)
            .hideAnimation(false)
            .build();

    private static final SExCharInfo EX_CHAR_INFO = SExCharInfo.builder()
            .objectId(0x10000002)
            .race(5)
            .sex(1)
            .rootClassId(192)
            .pvpFlag(1)
            .reputation(-120)
            .title("Hunter")
            .clanId(0x10000010)
            .allianceId(0x10000020)
            .classId(193)
            .x(-71338)
            .y(258271)
            .z(-3104)
            .vehicleId(0)
            .name("Bob")
            .dead(true)
            .build();

    private static final SExItemScore EX_ITEM_SCORE = SExItemScore.builder()
            .gearScore(15000)
            .equipment(9000)
            .relics(2000)
            .relicCollection(1500)
            .adenLab(1000)
            .ensoul(1000)
            .bless(500)
            .build();

    private static final SVersionCheck KEY = SVersionCheck.builder()
            .key(bytes("0102030405060708"))
            .encrypted(true)
            .serverId(3)
            .build();

    private static final SMagicSkillLaunched MAGIC_SKILL_LAUNCHED = SMagicSkillLaunched.builder()
            .castingType(0)
            .objectId(0x10000101)
            .skillId(4072)
            .skillLevel(6)
            .targetIds(List.of(0x10000001, 0x10000101))
            .build();

    private static final SNpcInfo NPC_INFO = SNpcInfo.builder()
            .objectId(0x10000101)
            .spawnAnimation(0)
            .mask(0xEDBC1CF008L)
            .attackable(true)
            .relations(0L)
            .npcId(20050)
            .position(SNpcInfo.Position.builder().x(-54304).y(116288).z(-3136).build())
            .heading(23963)
            .attackCastSpeed(SNpcInfo.AttackCastSpeed.builder()
                    .attackSpeed(333)
                    .castSpeed(330)
                    .build())
            .speedMultipliers(SNpcInfo.SpeedMultipliers.builder()
                    .movement(1.0f)
                    .attackSpeed(1.21f)
                    .build())
            .alive(true)
            .running(false)
            .petEvolutionId(0)
            .currentHp(1265L)
            .currentMp(234)
            .maxHp(1265L)
            .maxMp(234)
            .visualState(4)
            .showName(true)
            .abnormalVisualEffects(List.of())
            .build();

    private static final SNpcInfo NPC_INFO_EQUIPPED_WITH_TITLE = SNpcInfo.builder()
            .objectId(0x10000102)
            .spawnAnimation(0)
            .mask(0xEDFC1CF208L)
            .attackable(false)
            .relations(0L)
            .title("Начальник Стражи")
            .npcId(30332)
            .position(SNpcInfo.Position.builder().x(-14368).y(121225).z(-2968).build())
            .heading(15672)
            .attackCastSpeed(SNpcInfo.AttackCastSpeed.builder()
                    .attackSpeed(333)
                    .castSpeed(330)
                    .build())
            .speedMultipliers(SNpcInfo.SpeedMultipliers.builder()
                    .movement(1.0f)
                    .attackSpeed(1.21f)
                    .build())
            .equipment(SNpcInfo.Equipment.builder()
                    .rightHandId(129)
                    .armorId(0)
                    .leftHandId(102)
                    .build())
            .alive(true)
            .running(false)
            .petEvolutionId(0)
            .currentHp(4229L)
            .currentMp(28731)
            .maxHp(4229L)
            .maxMp(28731)
            .visualState(4)
            .showName(true)
            .abnormalVisualEffects(List.of())
            .build();

    private static final SNpcInfo NPC_INFO_SUMMON_IN_CLAN = SNpcInfo.builder()
            .objectId(0x10000103)
            .spawnAnimation(0)
            .mask(0xEDFC1CF278L)
            .attackable(false)
            .relations(0L)
            .title("Spectre")
            .npcId(16128)
            .position(SNpcInfo.Position.builder().x(148946).y(21121).z(-2054).build())
            .heading(9942)
            .attackCastSpeed(SNpcInfo.AttackCastSpeed.builder()
                    .attackSpeed(972)
                    .castSpeed(961)
                    .build())
            .speedMultipliers(SNpcInfo.SpeedMultipliers.builder()
                    .movement(1.4777777f)
                    .attackSpeed(3.5236666f)
                    .build())
            .equipment(SNpcInfo.Equipment.builder()
                    .rightHandId(687012)
                    .armorId(0)
                    .leftHandId(0)
                    .build())
            .alive(true)
            .running(true)
            .petEvolutionId(16128)
            .currentHp(16496L)
            .currentMp(5452)
            .maxHp(16496L)
            .maxMp(5515)
            .pvpFlag(0)
            .reputation(0)
            .clan(SNpcInfo.Clan.builder()
                    .clanId(0x10000010)
                    .crestId(8193)
                    .largeCrestId(0)
                    .allianceId(0)
                    .allianceCrestId(0)
                    .build())
            .visualState(4)
            .showName(true)
            .abnormalVisualEffects(List.of(440))
            .build();

    private static final SNpcInfo NPC_INFO_WITHOUT_VISUAL_STATE = SNpcInfo.builder()
            .objectId(0x10000104)
            .spawnAnimation(0)
            .mask(0xEDBC1CF268L)
            .attackable(false)
            .relations(0L)
            .title("Alice")
            .npcId(15608)
            .position(SNpcInfo.Position.builder().x(147535).y(22713).z(-1976).build())
            .heading(2683)
            .attackCastSpeed(SNpcInfo.AttackCastSpeed.builder()
                    .attackSpeed(434)
                    .castSpeed(400)
                    .build())
            .speedMultipliers(SNpcInfo.SpeedMultipliers.builder()
                    .movement(0.954023f)
                    .attackSpeed(1.4666667f)
                    .build())
            .alive(true)
            .running(true)
            .petEvolutionId(0)
            .currentHp(7363L)
            .currentMp(3874)
            .maxHp(7363L)
            .maxMp(3874)
            .pvpFlag(0)
            .reputation(0)
            .visualState(0)
            .abnormalVisualEffects(List.of())
            .build();

    private static final SNpcInfo NPC_INFO_EMPTY_NAME = SNpcInfo.builder()
            .objectId(0x10000105)
            .spawnAnimation(0)
            .mask(0xFDBC1CF008L)
            .attackable(false)
            .relations(0L)
            .npcId(18551)
            .position(SNpcInfo.Position.builder().x(133693).y(7460).z(-4320).build())
            .heading(59450)
            .attackCastSpeed(SNpcInfo.AttackCastSpeed.builder()
                    .attackSpeed(333)
                    .castSpeed(330)
                    .build())
            .speedMultipliers(SNpcInfo.SpeedMultipliers.builder()
                    .movement(1.0f)
                    .attackSpeed(1.21f)
                    .build())
            .alive(true)
            .running(false)
            .petEvolutionId(0)
            .currentHp(4800L)
            .currentMp(2873)
            .maxHp(4800L)
            .maxMp(2873)
            .visualState(4)
            .showName(true)
            .abnormalVisualEffects(List.of())
            .build();

    private static final SNpcInfo NPC_INFO_EVERY_COMPONENT = SNpcInfo.builder()
            .objectId(0x10000106)
            .spawnAnimation(2)
            .mask(0xFFFFFFFFF8L)
            .attackable(true)
            .relations(0x0102030405060708L)
            .title("Guard")
            .npcId(20050)
            .position(SNpcInfo.Position.builder().x(-71338).y(258271).z(-3104).build())
            .heading(16384)
            .vehicleId(0x10000201)
            .attackCastSpeed(SNpcInfo.AttackCastSpeed.builder()
                    .attackSpeed(333)
                    .castSpeed(330)
                    .build())
            .speedMultipliers(SNpcInfo.SpeedMultipliers.builder()
                    .movement(1.0f)
                    .attackSpeed(1.25f)
                    .build())
            .equipment(SNpcInfo.Equipment.builder()
                    .rightHandId(158)
                    .armorId(0)
                    .leftHandId(18)
                    .build())
            .alive(true)
            .running(true)
            .swimOrFly(2)
            .team(1)
            .enchantEffect(3)
            .flying(1)
            .cloneObjectId(0x10000202)
            .petEvolutionId(4)
            .displayEffect(5)
            .transformationId(6)
            .currentHp(5000000000L)
            .currentMp(700)
            .maxHp(6000000000L)
            .maxMp(800)
            .summoned(2)
            .followInfo(SNpcInfo.FollowInfo.builder().unknown1(7).unknown2(8).build())
            .name("Grunt")
            .nameNpcStringId(1000001)
            .titleNpcStringId(1000002)
            .pvpFlag(1)
            .reputation(-120)
            .clan(SNpcInfo.Clan.builder()
                    .clanId(0x10000010)
                    .crestId(8193)
                    .largeCrestId(8194)
                    .allianceId(0x10000020)
                    .allianceCrestId(8195)
                    .build())
            .visualState(7)
            .showName(true)
            .abnormalVisualEffects(List.of(440, 7))
            .build();

    private static final SPledgeInfo PLEDGE_INFO = SPledgeInfo.builder()
            .serverId(2)
            .clanId(0x10000010)
            .clanName("Knights")
            .allianceName("Order")
            .build();

    private static final SStatusUpdate STATUS_UPDATE = SStatusUpdate.builder()
            .objectId(0x10000001)
            .casterId(0x10000002)
            .visible(true)
            .attributes(List.of(
                    new SStatusUpdate.Attribute(SStatusUpdate.CUR_HP, 5_000_000_000L),
                    new SStatusUpdate.Attribute(SStatusUpdate.MAX_HP, 6_000_000_000L),
                    new SStatusUpdate.Attribute(SStatusUpdate.CUR_CP, 700)))
            .build();

    private static final STeleportToLocation TELEPORT = STeleportToLocation.builder()
            .objectId(0x10000001)
            .x(-71338)
            .y(258271)
            .z(-3104)
            .heading(16384)
            .build();

    private static final SUserInfo.CurrentPoints CURRENT_POINTS = SUserInfo.CurrentPoints.builder()
            .hp(1000)
            .mp(500)
            .cp(700)
            .sp(1234L)
            .exp(836_000L)
            .expPercent(0.25)
            .build();

    private static final SUserInfo USER_INFO = SUserInfo.builder()
            .objectId(0x10000001)
            .relation(0)
            .basicInfo(SUserInfo.BasicInfo.builder()
                    .name("Alice")
                    .gm(false)
                    .race(5)
                    .sex(1)
                    .rootClassId(192)
                    .classId(193)
                    .level(20)
                    .build())
            .maxPoints(SUserInfo.MaxPoints.builder()
                    .maxHp(1200)
                    .maxMp(600)
                    .maxCp(800)
                    .build())
            .currentPoints(CURRENT_POINTS)
            .position(SUserInfo.Position.builder()
                    .x(-71338)
                    .y(258271)
                    .z(-3104)
                    .vehicleId(0)
                    .build())
            .clan(SUserInfo.Clan.builder()
                    .title("Hunter")
                    .clanId(0x10000010)
                    .allianceId(0x10000020)
                    .build())
            .social(SUserInfo.Social.builder()
                    .pvpFlag(1)
                    .reputation(-120)
                    .noblesse(true)
                    .hero(true)
                    .pkKills(1)
                    .pvpKills(2)
                    .build())
            .vitalityFame(
                    SUserInfo.VitalityFame.builder().vitality(140_000).fame(500).build())
            .inventoryLimit(125)
            .build();

    private static final SUserInfo USER_INFO_PARTIAL = SUserInfo.builder()
            .objectId(0x10000001)
            .currentPoints(CURRENT_POINTS)
            .build();

    private static final CLogin AUTH_LOGIN = CLogin.builder()
            .login("alice")
            .playOk2(2)
            .playOk1(1)
            .loginOk1(3)
            .loginOk2(4)
            .language(1)
            .extension(pattern(CLogin.MAX_EXTENSION, 90))
            .hwid(pattern(CLogin.HWID_BYTES, 3))
            .build();

    private static final CVersion PROTOCOL_VERSION = CVersion.builder()
            .version(557)
            .unknown1(0)
            .playOk2(2)
            .aacBlock(pattern(CVersion.AAC_BLOCK_BYTES, 5))
            .build();

    private static final CEnterWorld ENTER_WORLD = CEnterWorld.builder()
            .tracert(pattern(CEnterWorld.TRACERT_BYTES, 11))
            .unknown1(1)
            .unknown2(2)
            .unknown3(3)
            .unknown4(4)
            .unknown5(pattern(CEnterWorld.UNKNOWN5_BYTES, 17))
            .unknown6(6)
            .build();

    private static final CExUserHardwareInfo HARDWARE_INFO = CExUserHardwareInfo.builder()
            .macAddress("SYNTHETIC-ID-0001")
            .windowsPlatformId(2)
            .windowsMajorVersion(10)
            .windowsMinorVersion(0)
            .windowsBuildNumber(19045)
            .directxVersion(12)
            .directxRevision(1)
            .cpuName("Synthetic CPU 8-Core Model")
            .cpuSpeed(3000)
            .cpuCoreCount(8)
            .unknown1(1)
            .unknown2(2)
            .unknown3(3)
            .unknown4(4)
            .unknown5(5)
            .unknown6(6)
            .unknown7(7)
            .unknown8(8)
            .vgaName("Synthetic GPU 4000 Graphics")
            .vgaDriverVersion("10.2.3.4567")
            .build();

    private static final CExAutoplaySetting AUTO_PLAY = CExAutoplaySetting.builder()
            .options(0x0F)
            .active(true)
            .pickUp(false)
            .nextTargetMode(2)
            .shortRange(true)
            .potionPercent(60)
            .petPotionPercent(30)
            .respectfulHunting(true)
            .macroIndex(-1)
            .build();

    private static SCharacterSelectionInfo.Slot slot(String name, int objectId, boolean hero) {
        final List<Integer> paperdoll =
                new ArrayList<>(Collections.nCopies(SCharacterSelectionInfo.PAPERDOLL_SLOTS, 0));
        paperdoll.set(5, 2369);
        paperdoll.set(6, 1146);
        return SCharacterSelectionInfo.Slot.builder()
                .name(name)
                .objectId(objectId)
                .login("alice")
                .playOk1(7)
                .clanId(0)
                .sex(1)
                .race(5)
                .baseClassId(192)
                .serverId(2)
                .x(-71338)
                .y(258271)
                .z(-3104)
                .currentHp(80.5)
                .currentMp(30.25)
                .sp(1234L)
                .exp(836_000L)
                .expPercent(0.25)
                .level(20)
                .reputation(-120)
                .pkKills(1)
                .pvpKills(2)
                .paperdollItemIds(paperdoll)
                .hairStyle(1)
                .hairColor(2)
                .face(0)
                .maxHp(120.0)
                .maxMp(60.0)
                .deleteSeconds(0)
                .classId(193)
                .lastPlayed(hero)
                .available(true)
                .noblesse(true)
                .hero(hero)
                .build();
    }
}
