package app.l2nx.gs.adapter.api.kafka.commands.character.autohunt;

/**
 * Keys an auto hunt refusal puts in {@code CommandProblem.extensions}: {@link #REASON} holds an
 * {@code AutoHuntRefusalReason} name, {@link #FIELD} the {@code AutoHuntSettings} concept a settings refusal is about.
 */
public final class AutoHuntRefusal {

    private AutoHuntRefusal() {}

    public static final String REASON = "reason";

    public static final String FIELD = "field";
}
