/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

/**
 * How one command is played through the client's packets. It only says what is next: the runner sends, receives and
 * waits. One instance serves one command and one thread; after a step that ends it nothing more is called.
 *
 * <p>An exception after the first packet was sent means an unknown outcome, never a refusal.</p>
 *
 * @param <R> the outcome
 * @param <F> the command's refusal reasons
 */
public interface Scenario<R, F extends Enum<F>> {
    Step<R, F> start();

    /**
     * @param packet a server packet, opcode first, not encrypted; one the scenario does not expect is answered with
     *     {@link Step.Wait}
     */
    Step<R, F> onPacket(byte[] packet);

    /**
     * The server finished handling what was sent, or the runner waited long enough. Never {@link Step.Wait}: it ends the
     * scenario or sends what comes next.
     */
    Step<R, F> noMoreReplies();
}
