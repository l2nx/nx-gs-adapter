package app.l2nx.gs.adapter.api.kafka.events.privatestore.model;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Typed reads of the private store fee entries of {@link PrivateStoreMetadataKey}; none of them throws. */
public final class PrivateStoreMetadata {

    /** Not a policy cap: above it the seller's proceeds would go negative. */
    public static final int MAX_SELLER_APP_FEE_PERCENT = 100;

    // The market fee is always adena, and the metadata map carries only its count.
    private static final int ADENA_ITEM_TEMPLATE_ID = 57;

    private PrivateStoreMetadata() {}

    /** {@code null} when absent, unusable (non-numeric, negative) or {@code 0}: a deal rounded down took no fee. */
    public static @Nullable Fee sellerAppFee(@Nullable Map<String, String> metadata) {
        return adenaFee(metadata, PrivateStoreMetadataKey.SELLER_APP_FEE_ADENA);
    }

    /** {@code null} when absent or unusable (non-numeric, negative, above {@link #MAX_SELLER_APP_FEE_PERCENT}). */
    public static @Nullable Integer sellerAppFeePercent(@Nullable Map<String, String> metadata) {
        return percent(metadata, PrivateStoreMetadataKey.SELLER_APP_FEE_PERCENT, MAX_SELLER_APP_FEE_PERCENT);
    }

    /** {@code null} when absent, unusable (non-numeric, negative) or {@code 0}: a deal rounded down took no fee. */
    public static @Nullable Fee buyerAppFee(@Nullable Map<String, String> metadata) {
        return adenaFee(metadata, PrivateStoreMetadataKey.BUYER_APP_FEE_ADENA);
    }

    /** {@code null} when absent or unusable (non-numeric, negative). */
    public static @Nullable Integer buyerAppFeePercent(@Nullable Map<String, String> metadata) {
        return percent(metadata, PrivateStoreMetadataKey.BUYER_APP_FEE_PERCENT, Integer.MAX_VALUE);
    }

    private static @Nullable Fee adenaFee(@Nullable Map<String, String> metadata, PrivateStoreMetadataKey key) {
        Long adena = metadata == null ? null : parseLong(metadata.get(key.key()));
        if (adena == null || adena <= 0) {
            return null;
        }
        return Fee.of(ADENA_ITEM_TEMPLATE_ID, adena);
    }

    private static @Nullable Integer percent(
            @Nullable Map<String, String> metadata, PrivateStoreMetadataKey key, int maxPercent) {
        Integer percent = metadata == null ? null : parseInt(metadata.get(key.key()));
        if (percent == null || percent < 0 || percent > maxPercent) {
            return null;
        }
        return percent;
    }

    private static @Nullable Long parseLong(@Nullable String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static @Nullable Integer parseInt(@Nullable String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
