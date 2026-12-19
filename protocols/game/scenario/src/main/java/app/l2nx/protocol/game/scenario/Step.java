/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** What the runner of a {@link Scenario} does next. */
public sealed interface Step<R, F extends Enum<F>> {
    /** @param packets client packets, opcode first, not encrypted, in sending order */
    record Send<R, F extends Enum<F>>(List<byte[]> packets) implements Step<R, F> {
        public Send {
            packets = List.copyOf(packets);
        }
    }

    record Wait<R, F extends Enum<F>>() implements Step<R, F> {}

    record Done<R, F extends Enum<F>>(R outcome) implements Step<R, F> {}

    /** The server refused and nothing was spent. */
    record Refused<R, F extends Enum<F>>(F reason) implements Step<R, F> {}

    /**
     * The deciding request was sent and no answer settled it. For a runner inside the server, whose handler has ended,
     * it is a refusal unless something was spent; for one outside, the answer may be lost and the outcome is unknown.
     *
     * @param hint the likely refusal, {@code null} when nothing points to one
     */
    record Unanswered<R, F extends Enum<F>>(@Nullable F hint) implements Step<R, F> {}
}
