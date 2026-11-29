package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Getting a dead character up at a restart point from the app. */
public final class ReviveRules {

    private final boolean enabled;
    private final ReviveTownMode townMode;
    private final List<String> townSpotPools;

    private ReviveRules(Builder b) {
        Objects.requireNonNull(b.townMode, "AppRules.character.revive.townMode is required");
        Objects.requireNonNull(b.townSpotPools, "AppRules.character.revive.townSpotPools is required");
        Set<String> seen = new HashSet<String>();
        for (String pool : b.townSpotPools) {
            if (pool == null || !AppRules.isSpotPoolName(pool)) {
                throw new IllegalArgumentException("AppRules.character.revive.townSpotPools: every name must be 1-32"
                        + " characters of a-z, 0-9 and _: '" + pool + "'");
            }
            if (!seen.add(pool)) {
                throw new IllegalArgumentException(
                        "AppRules.character.revive.townSpotPools: '" + pool + "' is listed twice");
            }
        }
        if (!townSpotPoolsSuffice(b.townMode, b.townSpotPools)) {
            throw new IllegalArgumentException("AppRules.character.revive.townSpotPools is required while townMode is "
                    + ReviveTownMode.SPOT_POOL);
        }
        this.enabled = b.enabled;
        this.townMode = b.townMode;
        this.townSpotPools = b.townSpotPools.isEmpty()
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(b.townSpotPools));
    }

    public static boolean townSpotPoolsSuffice(ReviveTownMode mode, List<String> pools) {
        return mode != ReviveTownMode.SPOT_POOL || !pools.isEmpty();
    }

    public boolean enabled() {
        return enabled;
    }

    public ReviveTownMode townMode() {
        return townMode;
    }

    /** Pools a {@link ReviveTownMode#SPOT_POOL} revive picks from; empty unless set. */
    public List<String> townSpotPools() {
        return townSpotPools;
    }

    Builder toBuilder() {
        return new Builder().enabled(enabled).townMode(townMode).townSpotPools(townSpotPools);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReviveRules)) return false;
        ReviveRules that = (ReviveRules) o;
        return enabled == that.enabled && townMode == that.townMode && townSpotPools.equals(that.townSpotPools);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, townMode, townSpotPools);
    }

    @Override
    public String toString() {
        return "ReviveRules[enabled=" + enabled + ", townMode=" + townMode + ", townSpotPools=" + townSpotPools + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private ReviveTownMode townMode = ReviveTownMode.NATIVE;
        private List<String> townSpotPools = Collections.<String>emptyList();

        Builder() {}

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder townMode(ReviveTownMode townMode) {
            this.townMode = townMode;
            return this;
        }

        public Builder townSpotPools(List<String> townSpotPools) {
            this.townSpotPools = townSpotPools;
            return this;
        }

        ReviveRules build() {
            return new ReviveRules(this);
        }
    }
}
