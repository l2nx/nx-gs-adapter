/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.c;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SSystemMsgTest {
    /** The kinds no captured frame carries, with the values at the edge of their width. */
    private static final SSystemMsg OTHER_KINDS = new SSystemMsg(
            2000,
            List.of(
                    new SystemMessageParam.Text("t"),
                    new SystemMessageParam.CastleName(0xFFFF),
                    SystemMessageParam.ZoneName.builder().x(-8).y(9).z(10).build(),
                    new SystemMessageParam.ElementName(0xFF),
                    new SystemMessageParam.InstanceName(12),
                    new SystemMessageParam.DoorName(13),
                    new SystemMessageParam.SystemString(14),
                    new SystemMessageParam.ClassName(217),
                    SystemMessageParam.Popup.builder()
                            .targetObjectId(16)
                            .attackerObjectId(17)
                            .value(-18)
                            .build(),
                    new SystemMessageParam.ByteNumber(20)));

    private static final String OTHER_KINDS_FRAME = "62" + h(2000) + c(10)
            + c(0) + s("t")
            + c(5) + h(0xFFFF)
            + c(7) + d(-8) + d(9) + d(10)
            + c(9) + c(0xFF)
            + c(10) + h(12)
            + c(11) + d(13)
            + c(13) + h(14)
            + c(15) + h(217)
            + c(16) + d(16) + d(17) + d(-18)
            + c(20) + c(20);

    /** Frames captured from an Essence 557 server, a character name replaced by "Alice". */
    static Stream<Arguments> captured() {
        return Stream.of(
                Arguments.of("no parameters", "622c0900", new SSystemMsg(2348)),
                Arguments.of(
                        "long",
                        "62340001060600000000000000",
                        new SSystemMsg(52, List.of(new SystemMessageParam.LongNumber(6)))),
                Arguments.of(
                        "skill",
                        "626e00010450cb000001000000",
                        new SSystemMsg(
                                110,
                                List.of(SystemMessageParam.SkillName.builder()
                                        .id(52048)
                                        .level(1)
                                        .subLevel(0)
                                        .build()))),
                Arguments.of(
                        "item and int",
                        "621d000203d70b000001c8000000",
                        new SSystemMsg(
                                29,
                                List.of(new SystemMessageParam.ItemName(3031), new SystemMessageParam.IntNumber(200)))),
                Arguments.of(
                        "npc and player name",
                        "62d8080202bd9b0f000c" + s("Alice"),
                        new SSystemMsg(
                                2264,
                                List.of(
                                        new SystemMessageParam.NpcName(1022909),
                                        new SystemMessageParam.PlayerName("Alice")))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("captured")
    void readAndWrite_shouldMatchTheCapturedFrame(String name, String frame, SSystemMsg message) {
        assertThat(read(frame.substring(2), SSystemMsg::read)).isEqualTo(message);
        assertThat(written(message::write)).isEqualTo(frame);
    }

    @Test
    void readAndWrite_shouldCoverTheOtherKinds() {
        assertThat(written(OTHER_KINDS::write)).isEqualTo(OTHER_KINDS_FRAME);
        assertThat(read(OTHER_KINDS_FRAME.substring(2), SSystemMsg::read)).isEqualTo(OTHER_KINDS);
    }

    @Test
    void constructor_shouldRefuseAnIdOutsideTheWireShort() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SSystemMsg(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> new SSystemMsg(0x10000));
    }

    @Nested
    class UnreadableParameters {
        static Stream<Arguments> unreadable() {
            return Stream.of(
                    Arguments.of("unknown type", c(2) + c(1) + d(5) + c(99) + d(0)),
                    Arguments.of("value cut short", c(1) + c(3) + h(7)),
                    Arguments.of("text without its end", c(1) + c(0) + h('a')),
                    Arguments.of("fewer than counted", c(2) + c(1) + d(5)),
                    Arguments.of("no count", ""));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("unreadable")
        void read_shouldKeepTheId(String name, String params) {
            final SSystemMsg actual = read(h(2303) + params, SSystemMsg::read);

            assertThat(actual.id()).isEqualTo(2303);
            assertThat(actual.params()).isNull();
        }

        @Test
        void read_shouldFail_whenTheIdItselfIsCutShort() {
            assertThatThrownBy(() -> read("ff", SSystemMsg::read)).isInstanceOf(PacketDecodeException.class);
        }
    }
}
