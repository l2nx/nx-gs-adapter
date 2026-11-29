package app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change;

/**
 * Keys a class-change refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code ClassChangeRefusalReason} name.
 */
public final class ClassChangeRefusal {

    private ClassChangeRefusal() {}

    public static final String REASON = "reason";
}
