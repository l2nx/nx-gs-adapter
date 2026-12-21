package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class ShopRules {

    private final boolean enabled;
    private final List<Long> npcTemplateIds;
    private final boolean communityBoard;
    private final PercentFeeRules buyFee;

    private ShopRules(Builder b) {
        this.enabled = b.enabled;
        this.npcTemplateIds = AppRules.templateIds("character.shop.npcTemplateIds", b.npcTemplateIds);
        this.communityBoard = b.communityBoard;
        this.buyFee = b.buyFee.build("character.shop.buyFee");
    }

    public boolean enabled() {
        return enabled;
    }

    /** The allowlist of NPCs whose shops the app may open; empty: none. */
    public List<Long> npcTemplateIds() {
        return npcTemplateIds;
    }

    /** The app may open the shops of the Community Board. */
    public boolean communityBoard() {
        return communityBoard;
    }

    /** Taken after a successful purchase, counted from its price with the game's tax. */
    public PercentFeeRules buyFee() {
        return buyFee;
    }

    Builder toBuilder() {
        return new Builder(buyFee.toBuilder())
                .enabled(enabled)
                .npcTemplateIds(npcTemplateIds)
                .communityBoard(communityBoard);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopRules)) return false;
        ShopRules that = (ShopRules) o;
        return enabled == that.enabled
                && npcTemplateIds.equals(that.npcTemplateIds)
                && communityBoard == that.communityBoard
                && buyFee.equals(that.buyFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, npcTemplateIds, communityBoard, buyFee);
    }

    @Override
    public String toString() {
        return "ShopRules[enabled=" + enabled + ", npcTemplateIds=" + npcTemplateIds + ", communityBoard="
                + communityBoard + ", buyFee=" + buyFee + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private List<Long> npcTemplateIds = Collections.<Long>emptyList();
        private boolean communityBoard;
        private final PercentFeeRules.Builder buyFee;

        Builder() {
            this(new PercentFeeRules.Builder());
        }

        private Builder(PercentFeeRules.Builder buyFee) {
            this.buyFee = buyFee;
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder npcTemplateIds(List<Long> npcTemplateIds) {
            this.npcTemplateIds = npcTemplateIds;
            return this;
        }

        public Builder communityBoard(boolean communityBoard) {
            this.communityBoard = communityBoard;
            return this;
        }

        public Builder buyFee(Consumer<PercentFeeRules.Builder> change) {
            change.accept(buyFee);
            return this;
        }

        ShopRules build() {
            return new ShopRules(this);
        }
    }
}
