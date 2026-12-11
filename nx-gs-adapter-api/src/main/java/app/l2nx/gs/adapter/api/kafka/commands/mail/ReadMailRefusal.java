package app.l2nx.gs.adapter.api.kafka.commands.mail;

/**
 * Keys a {@link ReadMailCommand} refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code ReadMailRefusalReason} name.
 */
public final class ReadMailRefusal {

    private ReadMailRefusal() {}

    public static final String REASON = "reason";
}
