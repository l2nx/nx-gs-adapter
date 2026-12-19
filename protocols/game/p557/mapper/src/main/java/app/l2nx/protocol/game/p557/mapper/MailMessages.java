/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.scenario.Step;
import org.jspecify.annotations.Nullable;

/** Ending for a server message with no success after it: refused, or unanswered with a hint when causes are many. */
final class MailMessages {
    static final int MSG_ITEM_CANNOT_BE_SENT = 2974;
    static final int MSG_ITEM_RECEIVED = 3012;

    private static final int MSG_RECEIVER_BLOCKED_SENDER = 1228;
    private static final int MSG_RECEIVER_IS_GM = 1370;
    private static final int MSG_COD_WITHOUT_ITEM = 2966;
    private static final int MSG_MAILBOX_FULL = 2968;
    private static final int MSG_SENT_TOO_SOON = 2969;
    private static final int MSG_SEND_OUTSIDE_PEACE_ZONE = 2970;
    private static final int MSG_SEND_WHILE_TRADING = 2971;
    private static final int MSG_SEND_WHILE_STORE_OPEN = 2972;
    private static final int MSG_SEND_WHILE_ENCHANTING = 2973;
    private static final int MSG_SEND_WITHOUT_ADENA = 2975;
    private static final int MSG_RECEIVE_OUTSIDE_PEACE_ZONE = 2976;
    private static final int MSG_RECEIVE_WHILE_TRADING = 2977;
    private static final int MSG_RECEIVE_WHILE_STORE_OPEN = 2978;
    private static final int MSG_RECEIVE_WHILE_ENCHANTING = 2979;
    private static final int MSG_RECEIVE_WITHOUT_ADENA = 2980;
    private static final int MSG_RECEIVE_INVENTORY_FULL = 2981;
    private static final int MSG_CANCEL_OUTSIDE_PEACE_ZONE = 2982;
    private static final int MSG_CANCEL_WHILE_TRADING = 2983;
    private static final int MSG_CANCEL_WHILE_STORE_OPEN = 2984;
    private static final int MSG_CANCEL_WHILE_ENCHANTING = 2985;
    private static final int MSG_CANCEL_INVENTORY_FULL = 2988;
    private static final int MSG_RECEIVER_NOT_FOUND = 3002;
    private static final int MSG_TOO_MANY_ITEMS = 3016;
    private static final int MSG_SEND_TO_SELF = 3019;
    private static final int MSG_ALREADY_RECEIVED = 3030;
    private static final int MSG_MAIL_OUTSIDE_PEACE_ZONE = 3066;
    private static final int MSG_RECEIVER_NAME_TOO_LONG = 3074;
    private static final int MSG_TEXT_TOO_LONG = 3075;

    private MailMessages() {}

    static @Nullable Step<MailRef, MailRefusalReason> ofSend(int message) {
        return switch (message) {
            case MSG_RECEIVER_BLOCKED_SENDER -> refused(MailRefusalReason.RECEIVER_BLOCKED_SENDER);
            case MSG_RECEIVER_IS_GM -> refused(MailRefusalReason.RECEIVER_GM_ONLY);
            case MSG_COD_WITHOUT_ITEM -> refused(MailRefusalReason.COD_REQUIRES_ITEMS);
            case MSG_SENT_TOO_SOON -> refused(MailRefusalReason.MAIL_SEND_TOO_SOON);
            case MSG_SEND_WHILE_TRADING -> refused(MailRefusalReason.TRADE_OPEN);
            case MSG_SEND_WHILE_STORE_OPEN -> refused(MailRefusalReason.STORE_OPEN);
            case MSG_SEND_WHILE_ENCHANTING -> refused(MailRefusalReason.CHARACTER_BUSY);
            case MSG_SEND_WITHOUT_ADENA -> refused(MailRefusalReason.NOT_ENOUGH_ADENA);
            case MSG_RECEIVER_NOT_FOUND -> refused(MailRefusalReason.RECEIVER_NOT_FOUND);
            case MSG_TOO_MANY_ITEMS -> refused(MailRefusalReason.TOO_MANY_ATTACHMENTS);
            case MSG_SEND_TO_SELF -> refused(MailRefusalReason.SELF_SEND);
            case MSG_RECEIVER_NAME_TOO_LONG, MSG_TEXT_TOO_LONG -> refused(MailRefusalReason.TEXT_TOO_LONG);
            // The sender's mailbox or the receiver's.
            case MSG_MAILBOX_FULL -> hint(MailRefusalReason.MAILBOX_FULL);
            // Also a jailed character.
            case MSG_SEND_OUTSIDE_PEACE_ZONE -> hint(MailRefusalReason.NOT_IN_PEACE_ZONE);
            // Also too little adena for the attached adena and the fee together.
            case MSG_ITEM_CANNOT_BE_SENT -> hint(MailRefusalReason.ITEM_NOT_MAILABLE);
            default -> null;
        };
    }

    static @Nullable Step<MailRef, MailRefusalReason> ofAccept(int message) {
        return switch (message) {
            case MSG_RECEIVE_WHILE_TRADING -> refused(MailRefusalReason.TRADE_OPEN);
            case MSG_RECEIVE_WHILE_STORE_OPEN -> refused(MailRefusalReason.STORE_OPEN);
            case MSG_RECEIVE_WHILE_ENCHANTING -> refused(MailRefusalReason.CHARACTER_BUSY);
            case MSG_RECEIVE_WITHOUT_ADENA -> refused(MailRefusalReason.NOT_ENOUGH_ADENA);
            // Also a jailed character.
            case MSG_RECEIVE_OUTSIDE_PEACE_ZONE -> hint(MailRefusalReason.NOT_IN_PEACE_ZONE);
            // Slots, weight or too much adena.
            case MSG_RECEIVE_INVENTORY_FULL -> hint(MailRefusalReason.INVENTORY_FULL);
            default -> null;
        };
    }

    static @Nullable Step<MailRef, MailRefusalReason> ofReturn(int message) {
        return switch (message) {
            case MSG_RECEIVE_WHILE_TRADING -> refused(MailRefusalReason.TRADE_OPEN);
            case MSG_MAIL_OUTSIDE_PEACE_ZONE -> refused(MailRefusalReason.NOT_IN_PEACE_ZONE);
            default -> null;
        };
    }

    static @Nullable Step<MailRef, MailRefusalReason> ofCancel(int message) {
        return switch (message) {
            case MSG_CANCEL_OUTSIDE_PEACE_ZONE -> refused(MailRefusalReason.NOT_IN_PEACE_ZONE);
            case MSG_CANCEL_WHILE_TRADING -> refused(MailRefusalReason.TRADE_OPEN);
            case MSG_CANCEL_WHILE_STORE_OPEN -> refused(MailRefusalReason.STORE_OPEN);
            case MSG_CANCEL_WHILE_ENCHANTING -> refused(MailRefusalReason.CHARACTER_BUSY);
            case MSG_ALREADY_RECEIVED -> refused(MailRefusalReason.MAIL_ALREADY_ACCEPTED);
            // Slots or weight.
            case MSG_CANCEL_INVENTORY_FULL -> hint(MailRefusalReason.INVENTORY_FULL);
            default -> null;
        };
    }

    static @Nullable Step<MailRef, MailRefusalReason> ofDelete(int message) {
        return message == MSG_MAIL_OUTSIDE_PEACE_ZONE ? refused(MailRefusalReason.NOT_IN_PEACE_ZONE) : null;
    }

    private static Step<MailRef, MailRefusalReason> refused(MailRefusalReason reason) {
        return new Step.Refused<>(reason);
    }

    private static Step<MailRef, MailRefusalReason> hint(MailRefusalReason reason) {
        return new Step.Unanswered<>(reason);
    }
}
