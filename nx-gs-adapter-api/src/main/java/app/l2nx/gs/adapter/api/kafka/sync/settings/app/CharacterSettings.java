package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class CharacterSettings {

    private final ReviveSettings revive;
    private final @Nullable ClassChangeSettings classChange;
    private final @Nullable ItemEnchantSettings itemEnchant;

    public CharacterSettings(
            ReviveSettings revive,
            @Nullable ClassChangeSettings classChange,
            @Nullable ItemEnchantSettings itemEnchant) {
        this.revive = Objects.requireNonNull(revive, "CharacterSettings.revive is required");
        this.classChange = classChange;
        this.itemEnchant = itemEnchant;
    }

    public ReviveSettings getRevive() {
        return revive;
    }

    /**
     * {@code null}: the host runs an adapter older than this group, which knows no class change; read as no class
     * change on this server.
     */
    public @Nullable ClassChangeSettings getClassChange() {
        return classChange;
    }

    /**
     * {@code null}: the host runs an adapter older than this group, which knows no item enchant; read as no item
     * enchant on this server.
     */
    public @Nullable ItemEnchantSettings getItemEnchant() {
        return itemEnchant;
    }

    public Builder toBuilder() {
        return new Builder().revive(revive).classChange(classChange).itemEnchant(itemEnchant);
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
                && Objects.equals(itemEnchant, that.itemEnchant);
    }

    @Override
    public int hashCode() {
        return Objects.hash(revive, classChange, itemEnchant);
    }

    @Override
    public String toString() {
        return "CharacterSettings[revive=" + revive + ", classChange=" + classChange + ", itemEnchant=" + itemEnchant
                + "]";
    }

    public static final class Builder {
        private @Nullable ReviveSettings revive;
        private @Nullable ClassChangeSettings classChange;
        private @Nullable ItemEnchantSettings itemEnchant;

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

        public CharacterSettings build() {
            return new CharacterSettings(revive, classChange, itemEnchant);
        }
    }
}
