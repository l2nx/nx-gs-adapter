package app.l2nx.gs.adapter.api.kafka.commands.mail.model;

import app.l2nx.gs.adapter.api.kafka.commands.mail.ReadMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.ReadMailRefusal;

/**
 * Wire value of {@link ReadMailRefusal#REASON} on refusals of {@link ReadMailCommand} is the constant name; a consumer
 * tolerates a token it does not know (an older api against a newer host). Malformed commands carry {@code field}
 * instead.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #MAIL_NOT_FOUND}</td></tr>
 * </table>
 */
public enum ReadMailRefusalReason {

    /** Also a mail whose receiver is another character. */
    MAIL_NOT_FOUND
}
