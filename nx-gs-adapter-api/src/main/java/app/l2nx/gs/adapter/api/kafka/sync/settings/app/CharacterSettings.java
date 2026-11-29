package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class CharacterSettings {

    private final ReviveSettings revive;
    private final @Nullable ClassChangeSettings classChange;

    public CharacterSettings(ReviveSettings revive, @Nullable ClassChangeSettings classChange) {
        this.revive = Objects.requireNonNull(revive, "CharacterSettings.revive is required");
        this.classChange = classChange;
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

    public Builder toBuilder() {
        return new Builder().revive(revive).classChange(classChange);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterSettings)) return false;
        CharacterSettings that = (CharacterSettings) o;
        return Objects.equals(revive, that.revive) && Objects.equals(classChange, that.classChange);
    }

    @Override
    public int hashCode() {
        return Objects.hash(revive, classChange);
    }

    @Override
    public String toString() {
        return "CharacterSettings[revive=" + revive + ", classChange=" + classChange + "]";
    }

    public static final class Builder {
        private @Nullable ReviveSettings revive;
        private @Nullable ClassChangeSettings classChange;

        public Builder revive(ReviveSettings revive) {
            this.revive = revive;
            return this;
        }

        public Builder classChange(@Nullable ClassChangeSettings classChange) {
            this.classChange = classChange;
            return this;
        }

        public CharacterSettings build() {
            return new CharacterSettings(revive, classChange);
        }
    }
}
