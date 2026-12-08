package app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import org.jspecify.annotations.Nullable;

public enum TeleportDestinationType {
    /** A point the player saved in the game ("My Teleports"). */
    BOOKMARK;

    /** {@code null} for a token this api does not know. */
    public static @Nullable TeleportDestinationType fromToken(@Nullable String token) {
        return Vocabularies.fromToken(TeleportDestinationType.class, token);
    }
}
