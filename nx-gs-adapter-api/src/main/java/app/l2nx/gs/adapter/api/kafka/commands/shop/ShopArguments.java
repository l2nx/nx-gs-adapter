package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ShopArguments {

    private ShopArguments() {}

    public static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
    }

    /** {@code null} passes: a missing text is {@code null}, never blank. */
    public static void requireNotBlank(@Nullable String value, String field) {
        if (value != null && value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    public static void requireEntryId(long entryId) {
        if (entryId < 0L) {
            throw new IllegalArgumentException("entryId must not be negative (got " + entryId + ")");
        }
    }

    public static void requireOpener(@Nullable ShopOpenerType type, @Nullable Integer npcTemplateId) {
        if (type != ShopOpenerType.NPC && type != ShopOpenerType.COMMUNITY_BOARD) {
            throw new IllegalArgumentException("opener must be NPC or COMMUNITY_BOARD (got " + type + ")");
        }
        if ((type == ShopOpenerType.NPC) != (npcTemplateId != null)) {
            throw new IllegalArgumentException(
                    "npcTemplateId is set exactly for NPC (opener=" + type + ", npcTemplateId=" + npcTemplateId + ")");
        }
        if (npcTemplateId != null) {
            requirePositive(npcTemplateId, "npcTemplateId");
        }
    }

    static List<ShopClick> freezePath(@Nullable List<ShopClick> path) {
        List<ShopClick> frozen = freeze(path, "path");
        if (frozen.size() > OpenShopCommand.MAX_PATH) {
            throw new IllegalArgumentException(
                    "path must hold at most " + OpenShopCommand.MAX_PATH + " clicks (got " + frozen.size() + ")");
        }
        return frozen;
    }

    public static <T> List<T> freeze(@Nullable List<T> src, String field) {
        Objects.requireNonNull(src, field);
        // contains(null) throws on immutable lists, so scan by hand.
        for (T entry : src) {
            Objects.requireNonNull(entry, field + " must not hold null");
        }
        return Collections.unmodifiableList(new ArrayList<T>(src));
    }

    public static <T> List<T> freezeNonEmpty(@Nullable List<T> src, String field) {
        List<T> frozen = freeze(src, field);
        if (frozen.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be empty");
        }
        return frozen;
    }
}
