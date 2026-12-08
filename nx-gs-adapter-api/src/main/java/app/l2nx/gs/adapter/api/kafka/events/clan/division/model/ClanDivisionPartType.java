package app.l2nx.gs.adapter.api.kafka.events.clan.division.model;

/** Closed vocabulary: a new value ships in the api and on the platform before a host sends it. */
public enum ClanDivisionPartType {

    /** The right to register for the sieges of the division. */
    SIEGE,

    EPIC_BOSS,
    RAID_BOSS
}
