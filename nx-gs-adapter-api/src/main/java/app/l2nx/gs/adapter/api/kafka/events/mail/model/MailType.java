package app.l2nx.gs.adapter.api.kafka.events.mail.model;

/** A returned mail is always {@link #PLAYER}, whatever sender code the server uses for it. */
public enum MailType {
    PLAYER,

    /** The sender is not a character: the server, an NPC, the staff or the platform. */
    SYSTEM
}
