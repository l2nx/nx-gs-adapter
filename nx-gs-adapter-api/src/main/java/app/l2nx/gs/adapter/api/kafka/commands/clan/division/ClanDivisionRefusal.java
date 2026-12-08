package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import app.l2nx.gs.adapter.api.kafka.commands.clan.division.model.ClanDivisionPartRef;

/**
 * Keys a clan-division refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code ClanDivisionRefusalReason} name.
 */
public final class ClanDivisionRefusal {

    private ClanDivisionRefusal() {}

    public static final String REASON = "reason";

    /** With either reason: the first offending {@link ClanDivisionPartRef} of the command. */
    public static final String PART = "part";
}
