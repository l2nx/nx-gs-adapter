package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ShopSettings {

    private final boolean enabled;
    private final boolean communityBoard;
    private final List<Long> npcTemplateIds;
    private final PercentFeeSettings buyFee;

    public ShopSettings(boolean enabled, boolean communityBoard, List<Long> npcTemplateIds, PercentFeeSettings buyFee) {
        this.enabled = enabled;
        this.communityBoard = communityBoard;
        this.npcTemplateIds = Collections.unmodifiableList(
                new ArrayList<Long>(Objects.requireNonNull(npcTemplateIds, "ShopSettings.npcTemplateIds is required")));
        this.buyFee = Objects.requireNonNull(buyFee, "ShopSettings.buyFee is required");
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** The app may open the shops of the Community Board. */
    public boolean isCommunityBoard() {
        return communityBoard;
    }

    /** The NPCs whose shops the app may open; empty: none. */
    public List<Long> getNpcTemplateIds() {
        return npcTemplateIds;
    }

    public PercentFeeSettings getBuyFee() {
        return buyFee;
    }

    public Builder toBuilder() {
        return new Builder()
                .enabled(enabled)
                .communityBoard(communityBoard)
                .npcTemplateIds(npcTemplateIds)
                .buyFee(buyFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopSettings)) return false;
        ShopSettings that = (ShopSettings) o;
        return enabled == that.enabled
                && communityBoard == that.communityBoard
                && Objects.equals(npcTemplateIds, that.npcTemplateIds)
                && Objects.equals(buyFee, that.buyFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, communityBoard, npcTemplateIds, buyFee);
    }

    @Override
    public String toString() {
        return "ShopSettings[enabled=" + enabled + ", communityBoard=" + communityBoard + ", npcTemplateIds="
                + npcTemplateIds + ", buyFee=" + buyFee + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private boolean communityBoard;
        private @Nullable List<Long> npcTemplateIds;
        private @Nullable PercentFeeSettings buyFee;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder communityBoard(boolean communityBoard) {
            this.communityBoard = communityBoard;
            return this;
        }

        public Builder npcTemplateIds(@Nullable List<Long> npcTemplateIds) {
            this.npcTemplateIds = npcTemplateIds;
            return this;
        }

        public Builder buyFee(@Nullable PercentFeeSettings buyFee) {
            this.buyFee = buyFee;
            return this;
        }

        public ShopSettings build() {
            return new ShopSettings(enabled, communityBoard, npcTemplateIds, buyFee);
        }
    }
}
