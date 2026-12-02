package app.l2nx.gs.adapter.api.kafka.ops.model;

/** What kind of sender a heartbeat comes from; closed, the wire value is the constant name. */
public enum AdapterType {
    GAME_SERVER,

    /** Speaks the same wire without a game server JVM. */
    HEADLESS
}
