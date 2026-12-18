/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p267.serverpackets.reason.CharCreateFailReason;
import app.l2nx.protocol.game.p267.serverpackets.reason.CharDeleteFailReason;
import app.l2nx.protocol.game.p267.serverpackets.reason.LoginFailReason;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SimplePacketsTest {
    @Nested
    class EmptyPackets {
        @Test
        void write_shouldBeTheirOpcode() {
            assertThat(written(SActionFail.INSTANCE::write)).isEqualTo("1f");
            assertThat(written(SServerClose.INSTANCE::write)).isEqualTo("20");
            assertThat(written(SLogoutOk.INSTANCE::write)).isEqualTo("84");
            assertThat(written(SCharacterDeleteSuccess.INSTANCE::write)).isEqualTo("1d");
            assertThat(read("", SActionFail::read)).isSameAs(SActionFail.INSTANCE);
            assertThat(read("", SServerClose::read)).isSameAs(SServerClose.INSTANCE);
            assertThat(read("", SLogoutOk::read)).isSameAs(SLogoutOk.INSTANCE);
            assertThat(read("", SCharacterDeleteSuccess::read)).isSameAs(SCharacterDeleteSuccess.INSTANCE);
        }
    }

    @Nested
    class CharCreateOkCodec {
        @Test
        void write_shouldWriteItsConstant() {
            assertThat(written(SCharacterCreateSuccess.INSTANCE::write)).isEqualTo("0f" + d(1));
            assertThat(read(d(1), SCharacterCreateSuccess::read)).isSameAs(SCharacterCreateSuccess.INSTANCE);
        }
    }

    @Nested
    class RestartResponseCodec {
        @Test
        void write_shouldWriteTheAnswerAsAnInt() {
            assertThat(written(new SRestartResponse(true)::write)).isEqualTo("71" + d(1));
            assertThat(written(new SRestartResponse(false)::write)).isEqualTo("71" + d(0));
            assertThat(read(d(1), SRestartResponse::read)).isEqualTo(new SRestartResponse(true));
        }
    }

    @Nested
    class LoginFailCodec {
        @Test
        void write_shouldWriteTheReasonAsAnInt() {
            assertThat(written(new SLoginResult(LoginFailReason.SYSTEM_ERROR_LOGIN_LATER)::write))
                    .isEqualTo("0a" + d(1));
        }

        @ParameterizedTest
        @EnumSource(LoginFailReason.class)
        void read_shouldReadBackWhatWriteWrote(LoginFailReason reason) {
            assertThat(read(written(new SLoginResult(reason)::write).substring(2), SLoginResult::read))
                    .isEqualTo(new SLoginResult(reason));
        }
    }

    @Nested
    class CharCreateFailCodec {
        @Test
        void write_shouldWriteTheReasonAsAnInt() {
            assertThat(written(new SCharacterCreateFail(CharCreateFailReason.REASON_NAME_ALREADY_EXISTS)::write))
                    .isEqualTo("10" + d(2));
        }

        @ParameterizedTest
        @EnumSource(CharCreateFailReason.class)
        void read_shouldReadBackWhatWriteWrote(CharCreateFailReason reason) {
            assertThat(read(written(new SCharacterCreateFail(reason)::write).substring(2), SCharacterCreateFail::read))
                    .isEqualTo(new SCharacterCreateFail(reason));
        }
    }

    @Nested
    class CharDeleteFailCodec {
        @Test
        void write_shouldWriteTheReasonAsAnInt() {
            assertThat(
                            written(new SCharacterDeleteFail(
                                    CharDeleteFailReason.REASON_CLAN_LEADERS_MAY_NOT_BE_DELETED)::write))
                    .isEqualTo("1e" + d(3));
        }

        @ParameterizedTest
        @EnumSource(CharDeleteFailReason.class)
        void read_shouldReadBackWhatWriteWrote(CharDeleteFailReason reason) {
            assertThat(read(written(new SCharacterDeleteFail(reason)::write).substring(2), SCharacterDeleteFail::read))
                    .isEqualTo(new SCharacterDeleteFail(reason));
        }
    }

    @Nested
    class ReasonPackets {
        @Test
        void read_shouldFail_whenTheReasonIsUnknown() {
            assertThatThrownBy(() -> read(d(11), SLoginResult::read)).isInstanceOf(PacketDecodeException.class);
            assertThatThrownBy(() -> read(d(7), SCharacterCreateFail::read)).isInstanceOf(PacketDecodeException.class);
            assertThatThrownBy(() -> read(d(0), SCharacterDeleteFail::read)).isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void read_shouldFail_whenTheReasonIsMissing() {
            assertThatThrownBy(() -> read("01", SLoginResult::read)).isInstanceOf(PacketDecodeException.class);
        }
    }
}
