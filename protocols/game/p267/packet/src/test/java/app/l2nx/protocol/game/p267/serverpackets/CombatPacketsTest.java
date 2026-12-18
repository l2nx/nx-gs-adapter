/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.c;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p267.serverpackets.SAttack.Hit;
import app.l2nx.protocol.game.p267.serverpackets.SMagicSkillUse.GroundLocation;
import app.l2nx.protocol.game.p267.serverpackets.SStatusUpdate.Attribute;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CombatPacketsTest {
    @Nested
    class AttackCodec {
        private static final Hit FIRST =
                Hit.builder().targetObjectId(7).damage(120).flags(0xF0).build();
        private static final Hit SECOND =
                Hit.builder().targetObjectId(8).damage(0).flags(0x80).build();

        private static SAttack.SAttackBuilder attack() {
            return SAttack.builder()
                    .attackerObjectId(5)
                    .hit(FIRST)
                    .x(1)
                    .y(-2)
                    .z(3)
                    .extraHits(List.of())
                    .targetX(4)
                    .targetY(-5)
                    .targetZ(6);
        }

        @Test
        void write_shouldPutTheFirstHitInFrontOfTheAttackerPosition() {
            final String body = d(5) + d(7) + d(120) + c(0xF0) + d(1) + d(-2) + d(3) + h(0) + d(4) + d(-5) + d(6);
            final SAttack packet = attack().build();

            assertThat(read(body, SAttack::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("33" + body);
        }

        @Test
        void write_shouldPutTheExtraHitsBehindTheAttackerPosition() {
            final String body = d(5) + d(7) + d(120) + c(0xF0) + d(1) + d(-2) + d(3) + h(1) + d(8) + d(0) + c(0x80)
                    + d(4) + d(-5) + d(6);
            final SAttack packet = attack().extraHits(List.of(SECOND)).build();

            assertThat(read(body, SAttack::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("33" + body);
        }

        @Test
        void read_shouldFail_whenTheCountExceedsTheBody() {
            final String body = d(5) + d(7) + d(120) + c(0) + d(1) + d(-2) + d(3) + h(1000) + d(4) + d(-5) + d(6);

            assertThatThrownBy(() -> read(body, SAttack::read)).isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class MagicSkillUseCodec {
        private static final String HEAD = d(5) + d(7) + d(1177) + d(3) + d(1500) + d(6000) + d(1) + d(-2) + d(3);
        private static final String TARGET = d(4) + d(-5) + d(6);

        private static SMagicSkillUse.SMagicSkillUseBuilder skillUse() {
            return SMagicSkillUse.builder()
                    .objectId(5)
                    .targetObjectId(7)
                    .skillId(1177)
                    .skillLevel(3)
                    .hitTime(1500)
                    .reuseDelay(6000)
                    .x(1)
                    .y(-2)
                    .z(3)
                    .groundLocations(List.of())
                    .targetX(4)
                    .targetY(-5)
                    .targetZ(6);
        }

        @Test
        void write_shouldCountNoGroundLocation_whenThereIsNone() {
            final String body = HEAD + h(0) + h(0) + TARGET;
            final SMagicSkillUse packet = skillUse().build();

            assertThat(read(body, SMagicSkillUse::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("48" + body);
        }

        @Test
        void write_shouldPutTheGroundLocationInFrontOfTheTargetPosition() {
            final String body = HEAD + h(0) + h(1) + d(9) + d(-10) + d(11) + TARGET;
            final SMagicSkillUse packet = skillUse()
                    .groundLocations(
                            List.of(GroundLocation.builder().x(9).y(-10).z(11).build()))
                    .build();

            assertThat(read(body, SMagicSkillUse::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("48" + body);
        }

        @Test
        void read_shouldFail_whenTheCountExceedsTheBody() {
            assertThatThrownBy(() -> read(HEAD + h(0) + h(1000) + TARGET, SMagicSkillUse::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class DieCodec {
        @Test
        void write_shouldKeepEachFlagInItsPlace() {
            final String body = d(5) + d(1) + d(0) + d(1) + d(0) + d(1) + d(0) + d(1);
            final SDie packet = SDie.builder()
                    .objectId(5)
                    .canTeleport(true)
                    .toCastle(true)
                    .sweepable(true)
                    .toFortress(true)
                    .build();

            assertThat(read(body, SDie::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("00" + body);
        }

        @Test
        void read_shouldFail_whenTheLastFlagIsMissing() {
            assertThatThrownBy(() -> read(d(5) + d(1) + d(0) + d(1) + d(0) + d(1) + d(0), SDie::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class ReviveCodec {
        @Test
        void write_shouldRoundTripTheObject() {
            final SRevive packet = new SRevive(5);

            assertThat(read(d(5), SRevive::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("01" + d(5));
        }
    }

    @Nested
    class StatusUpdateCodec {
        @Test
        void write_shouldCountTheAttributes() {
            final String body = d(5) + d(2) + d(0x0a) + d(1000) + d(0x09) + d(750);
            final SStatusUpdate packet = SStatusUpdate.builder()
                    .objectId(5)
                    .attributes(List.of(
                            Attribute.builder()
                                    .id(SStatusUpdate.MAX_HP)
                                    .value(1000)
                                    .build(),
                            Attribute.builder()
                                    .id(SStatusUpdate.CUR_HP)
                                    .value(750)
                                    .build()))
                    .build();

            assertThat(read(body, SStatusUpdate::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("18" + body);
        }

        @Test
        void read_shouldFail_whenTheCountExceedsTheBody() {
            assertThatThrownBy(() -> read(d(5) + d(2) + d(0x09) + d(750), SStatusUpdate::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class MyTargetSelectedCodec {
        @ParameterizedTest(name = "color={0}")
        @ValueSource(ints = {0, 9, -9})
        void write_shouldRoundTripTheColor(int color) {
            final String body = d(5) + h(color) + d(0);
            final SMyTargetSelected packet =
                    SMyTargetSelected.builder().objectId(5).color(color).build();

            assertThat(read(body, SMyTargetSelected::read)).isEqualTo(packet);
            assertThat(written(packet::write)).isEqualTo("b9" + body);
        }

        @Test
        void read_shouldFail_whenTheTailIsMissing() {
            assertThatThrownBy(() -> read(d(5) + h(0), SMyTargetSelected::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }
}
