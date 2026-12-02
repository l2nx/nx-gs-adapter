package app.l2nx.gs.adapter.api.kafka.events.server.online.model;

import app.l2nx.gs.adapter.api.kafka.events.server.online.ServerOnlineSnapshotEvent;

/**
 * Key of {@link ServerOnlineSnapshotEvent#getBuckets()}. Buckets may overlap, so a total is never their sum.
 *
 * <p>An activity bucket counts every character with that activity whatever started it: an app fisher counts in
 * {@link #OFFLINE_FISHING}, not in {@link #FISHING}.</p>
 */
public enum ServerOnlineBucket {

    /** Required. Every character the host tracks, including offline trade sessions and bot-driven phantoms. */
    TOTAL,

    /** Required. Distinct active human players, deduplicated by a host-defined identity tuple (e.g. HWID + IP). */
    UNIQUE,

    OFFLINE_TRADE,

    FISHING,

    APP,

    OFFLINE_FISHING
}
