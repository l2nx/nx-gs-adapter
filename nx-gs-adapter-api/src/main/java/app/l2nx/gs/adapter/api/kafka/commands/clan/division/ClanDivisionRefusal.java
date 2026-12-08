package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

/**
 * Keys a clan-division refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code ClanDivisionRefusalReason} name.
 */
public final class ClanDivisionRefusal {

    private ClanDivisionRefusal() {}

    public static final String REASON = "reason";

    /** With {@code DIVISION_CONFLICT}: the list of division codes that cannot coexist in the clan's resulting set. */
    public static final String CONFLICTS = "conflicts";
}
