package app.l2nx.gs.adapter.api.domain.clan;

/**
 * A unit of a clan, named by meaning; closed, the constant name travels on the wire. The engine's numeric pledge type
 * a host maps from is noted per constant and never crosses the wire.
 */
public enum ClanSubunitType {

    /** The clan itself; every clan has it, so a subunit list never names it. Engine pledge type 0. */
    MAIN,

    /** Engine pledge type -1. */
    ACADEMY,

    /** Engine pledge type 100. */
    ROYAL_GUARD_1,

    /** Engine pledge type 200. */
    ROYAL_GUARD_2,

    /** Engine pledge type 1001. */
    ORDER_OF_KNIGHTS_1,

    /** Engine pledge type 1002. */
    ORDER_OF_KNIGHTS_2,

    /** Engine pledge type 2001. */
    ORDER_OF_KNIGHTS_3,

    /** Engine pledge type 2002. */
    ORDER_OF_KNIGHTS_4
}
