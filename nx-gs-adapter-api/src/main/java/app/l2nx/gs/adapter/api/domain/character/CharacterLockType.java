package app.l2nx.gs.adapter.api.domain.character;

/** A character lock a player sets on itself; closed, the wire value is the constant name. */
public enum CharacterLockType {

    /** Bound to an IP; the lock value is the plaintext IP. */
    IP,

    /** Bound to a computer; the lock value is the 64-hex HWID hash. */
    HWID,

    /** Item-trade actions bound to a computer; the lock value is the 64-hex HWID hash. */
    ITEM
}
