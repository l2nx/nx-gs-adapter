package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class CharacterSettings {

    private final ReviveSettings revive;
    private final @Nullable ClassChangeSettings classChange;
    private final @Nullable ItemEnchantSettings itemEnchant;
    private final @Nullable ItemAttributeSettings itemAttribute;

    public CharacterSettings(
            ReviveSettings revive,
            @Nullable ClassChangeSettings classChange,
            @Nullable ItemEnchantSettings itemEnchant,
            @Nullable ItemAttributeSettings itemAttribute) {
        this.revive = Objects.requireNonNull(revive, "CharacterSettings.revive is required");
        this.classChange = classChange;
        this.itemEnchant = itemEnchant;
        this.itemAttribute = itemAttribute;
    }

    public ReviveSettings getRevive() {
        return revive;
    }

    /**
     * {@code null}: the host adapter predates this group; read as no class change on this server.
     */
    public @Nullable ClassChangeSettings getClassChange() {
        return classChange;
    }

    /**
     * {@code null}: the host adapter predates this group; read as no item enchant on this server.
     */
    public @Nullable ItemEnchantSettings getItemEnchant() {
        return itemEnchant;
    }

    /**
     * {@code null}: the host adapter predates this group; read as no item attribute enchant on this server.
     */
    public @Nullable ItemAttributeSettings getItemAttribute() {
        return itemAttribute;
    }

    public Builder toBuilder() {
        return new Builder()
                .revive(revive)
                .classChange(classChange)
                .itemEnchant(itemEnchant)
                .itemAttribute(itemAttribute);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterSettings)) return false;
        CharacterSettings that = (CharacterSettings) o;
        return Objects.equals(revive, that.revive)
                && Objects.equals(classChange, that.classChange)
                && Objects.equals(itemEnchant, that.itemEnchant)
                && Objects.equals(itemAttribute, that.itemAttribute);
    }

    @Override
    public int hashCode() {
        return Objects.hash(revive, classChange, itemEnchant, itemAttribute);
    }

    @Override
    public String toString() {
        return "CharacterSettings[revive=" + revive + ", classChange=" + classChange + ", itemEnchant=" + itemEnchant
                + ", itemAttribute=" + itemAttribute + "]";
    }

    public static final class Builder {
        private @Nullable ReviveSettings revive;
        private @Nullable ClassChangeSettings classChange;
        private @Nullable ItemEnchantSettings itemEnchant;
        private @Nullable ItemAttributeSettings itemAttribute;

        public Builder revive(ReviveSettings revive) {
            this.revive = revive;
            return this;
        }

        public Builder classChange(@Nullable ClassChangeSettings classChange) {
            this.classChange = classChange;
            return this;
        }

        public Builder itemEnchant(@Nullable ItemEnchantSettings itemEnchant) {
            this.itemEnchant = itemEnchant;
            return this;
        }

        public Builder itemAttribute(@Nullable ItemAttributeSettings itemAttribute) {
            this.itemAttribute = itemAttribute;
            return this;
        }

        public CharacterSettings build() {
            return new CharacterSettings(revive, classChange, itemEnchant, itemAttribute);
        }
    }
}
