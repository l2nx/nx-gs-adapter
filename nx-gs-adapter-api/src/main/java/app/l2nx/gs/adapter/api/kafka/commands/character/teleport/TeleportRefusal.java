package app.l2nx.gs.adapter.api.kafka.commands.character.teleport;

/**
 * Keys a teleport refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code TeleportRefusalReason} name.
 */
public final class TeleportRefusal {

    private TeleportRefusal() {}

    public static final String REASON = "reason";
}
