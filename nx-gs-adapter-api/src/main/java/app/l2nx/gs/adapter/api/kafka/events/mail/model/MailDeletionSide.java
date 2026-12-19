package app.l2nx.gs.adapter.api.kafka.events.mail.model;

/** Each side has its own deleted flag: one side can delete while the other still sees the mail. */
public enum MailDeletionSide {
    SENDER,

    RECEIVER
}
