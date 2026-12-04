package app.l2nx.gs.adapter.api.kafka.commands.session;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class SyncAccountCharactersResult {

    private final List<Long> characterIds;

    public SyncAccountCharactersResult(List<Long> characterIds) {
        Objects.requireNonNull(characterIds, "SyncAccountCharactersResult.characterIds is required");
        this.characterIds = Collections.unmodifiableList(new ArrayList<Long>(characterIds));
    }

    /** Every character of the account on the server; the platform treats one missing from it as deleted. */
    public List<Long> getCharacterIds() {
        return characterIds;
    }

    public Builder toBuilder() {
        return new Builder().characterIds(characterIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SyncAccountCharactersResult)) return false;
        return Objects.equals(characterIds, ((SyncAccountCharactersResult) o).characterIds);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(characterIds);
    }

    @Override
    public String toString() {
        return "SyncAccountCharactersResult[characterIds=" + characterIds + "]";
    }

    public static final class Builder {
        private List<Long> characterIds;

        public Builder characterIds(List<Long> characterIds) {
            this.characterIds = characterIds;
            return this;
        }

        public SyncAccountCharactersResult build() {
            return new SyncAccountCharactersResult(characterIds);
        }
    }
}
