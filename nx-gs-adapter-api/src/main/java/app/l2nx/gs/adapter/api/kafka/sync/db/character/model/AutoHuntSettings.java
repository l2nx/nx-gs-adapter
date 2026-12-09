package app.l2nx.gs.adapter.api.kafka.sync.db.character.model;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Auto hunt settings as chronicle concepts. The three core concepts every Essence auto play has are required; every
 * other concept is {@code null} when the game server has no such setting, which is not the same as "off".
 */
public final class AutoHuntSettings {

    private final AutoHuntTargetMode targetMode;
    private final AutoHuntRangePreset rangePreset;
    private final boolean respectfulHunting;
    private final @Nullable Integer shortRangeRadius;
    private final @Nullable Integer longRangeRadius;
    private final @Nullable Boolean retaliatePvp;
    private final @Nullable Boolean retaliatePve;
    private final @Nullable Boolean zoneLock;
    private final @Nullable Boolean bossMode;
    private final @Nullable Boolean assistPartyLeader;
    private final @Nullable Boolean macroSimulation;
    private final @Nullable Boolean zoneCentering;
    private final @Nullable Boolean stayInPlace;
    private final @Nullable AutoHuntAoeMode aoeMode;
    private final @Nullable Integer aoeTargetLimit;
    private final @Nullable Boolean selfSkills;
    private final @Nullable Boolean singleDash;
    private final @Nullable Boolean buffWhileWalking;
    private final @Nullable Boolean stopOnMove;
    private final @Nullable Boolean townMode;
    private final @Nullable Boolean offlineOnDisconnect;

    public AutoHuntSettings(
            AutoHuntTargetMode targetMode,
            AutoHuntRangePreset rangePreset,
            boolean respectfulHunting,
            @Nullable Integer shortRangeRadius,
            @Nullable Integer longRangeRadius,
            @Nullable Boolean retaliatePvp,
            @Nullable Boolean retaliatePve,
            @Nullable Boolean zoneLock,
            @Nullable Boolean bossMode,
            @Nullable Boolean assistPartyLeader,
            @Nullable Boolean macroSimulation,
            @Nullable Boolean zoneCentering,
            @Nullable Boolean stayInPlace,
            @Nullable AutoHuntAoeMode aoeMode,
            @Nullable Integer aoeTargetLimit,
            @Nullable Boolean selfSkills,
            @Nullable Boolean singleDash,
            @Nullable Boolean buffWhileWalking,
            @Nullable Boolean stopOnMove,
            @Nullable Boolean townMode,
            @Nullable Boolean offlineOnDisconnect) {
        this.targetMode = Objects.requireNonNull(targetMode, "targetMode");
        this.rangePreset = Objects.requireNonNull(rangePreset, "rangePreset");
        this.respectfulHunting = respectfulHunting;
        this.shortRangeRadius = positive(shortRangeRadius, "shortRangeRadius");
        this.longRangeRadius = positive(longRangeRadius, "longRangeRadius");
        this.retaliatePvp = retaliatePvp;
        this.retaliatePve = retaliatePve;
        this.zoneLock = zoneLock;
        this.bossMode = bossMode;
        this.assistPartyLeader = assistPartyLeader;
        this.macroSimulation = macroSimulation;
        this.zoneCentering = zoneCentering;
        this.stayInPlace = stayInPlace;
        this.aoeMode = aoeMode;
        this.aoeTargetLimit = positive(aoeTargetLimit, "aoeTargetLimit");
        this.selfSkills = selfSkills;
        this.singleDash = singleDash;
        this.buffWhileWalking = buffWhileWalking;
        this.stopOnMove = stopOnMove;
        this.townMode = townMode;
        this.offlineOnDisconnect = offlineOnDisconnect;
    }

    private static @Nullable Integer positive(@Nullable Integer value, String field) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException("AutoHuntSettings." + field + " must be positive, got " + value);
        }
        return value;
    }

    public AutoHuntTargetMode getTargetMode() {
        return targetMode;
    }

    public AutoHuntRangePreset getRangePreset() {
        return rangePreset;
    }

    /** Do not take a target another player attacks. */
    public boolean isRespectfulHunting() {
        return respectfulHunting;
    }

    /** Game units. */
    public @Nullable Integer getShortRangeRadius() {
        return shortRangeRadius;
    }

    /** Game units. */
    public @Nullable Integer getLongRangeRadius() {
        return longRangeRadius;
    }

    public @Nullable Boolean getRetaliatePvp() {
        return retaliatePvp;
    }

    /** Attack back a monster that attacks the character from outside the targets. */
    public @Nullable Boolean getRetaliatePve() {
        return retaliatePve;
    }

    public @Nullable Boolean getZoneLock() {
        return zoneLock;
    }

    public @Nullable Boolean getBossMode() {
        return bossMode;
    }

    public @Nullable Boolean getAssistPartyLeader() {
        return assistPartyLeader;
    }

    public @Nullable Boolean getMacroSimulation() {
        return macroSimulation;
    }

    public @Nullable Boolean getZoneCentering() {
        return zoneCentering;
    }

    public @Nullable Boolean getStayInPlace() {
        return stayInPlace;
    }

    public @Nullable AutoHuntAoeMode getAoeMode() {
        return aoeMode;
    }

    /** Minimum targets for an area skill. */
    public @Nullable Integer getAoeTargetLimit() {
        return aoeTargetLimit;
    }

    public @Nullable Boolean getSelfSkills() {
        return selfSkills;
    }

    public @Nullable Boolean getSingleDash() {
        return singleDash;
    }

    public @Nullable Boolean getBuffWhileWalking() {
        return buffWhileWalking;
    }

    public @Nullable Boolean getStopOnMove() {
        return stopOnMove;
    }

    public @Nullable Boolean getTownMode() {
        return townMode;
    }

    /** The game itself moves the character into offline auto hunt when its connection drops. */
    public @Nullable Boolean getOfflineOnDisconnect() {
        return offlineOnDisconnect;
    }

    public Builder toBuilder() {
        return new Builder()
                .targetMode(targetMode)
                .rangePreset(rangePreset)
                .respectfulHunting(respectfulHunting)
                .shortRangeRadius(shortRangeRadius)
                .longRangeRadius(longRangeRadius)
                .retaliatePvp(retaliatePvp)
                .retaliatePve(retaliatePve)
                .zoneLock(zoneLock)
                .bossMode(bossMode)
                .assistPartyLeader(assistPartyLeader)
                .macroSimulation(macroSimulation)
                .zoneCentering(zoneCentering)
                .stayInPlace(stayInPlace)
                .aoeMode(aoeMode)
                .aoeTargetLimit(aoeTargetLimit)
                .selfSkills(selfSkills)
                .singleDash(singleDash)
                .buffWhileWalking(buffWhileWalking)
                .stopOnMove(stopOnMove)
                .townMode(townMode)
                .offlineOnDisconnect(offlineOnDisconnect);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutoHuntSettings)) return false;
        AutoHuntSettings that = (AutoHuntSettings) o;
        return targetMode == that.targetMode
                && rangePreset == that.rangePreset
                && respectfulHunting == that.respectfulHunting
                && Objects.equals(shortRangeRadius, that.shortRangeRadius)
                && Objects.equals(longRangeRadius, that.longRangeRadius)
                && Objects.equals(retaliatePvp, that.retaliatePvp)
                && Objects.equals(retaliatePve, that.retaliatePve)
                && Objects.equals(zoneLock, that.zoneLock)
                && Objects.equals(bossMode, that.bossMode)
                && Objects.equals(assistPartyLeader, that.assistPartyLeader)
                && Objects.equals(macroSimulation, that.macroSimulation)
                && Objects.equals(zoneCentering, that.zoneCentering)
                && Objects.equals(stayInPlace, that.stayInPlace)
                && aoeMode == that.aoeMode
                && Objects.equals(aoeTargetLimit, that.aoeTargetLimit)
                && Objects.equals(selfSkills, that.selfSkills)
                && Objects.equals(singleDash, that.singleDash)
                && Objects.equals(buffWhileWalking, that.buffWhileWalking)
                && Objects.equals(stopOnMove, that.stopOnMove)
                && Objects.equals(townMode, that.townMode)
                && Objects.equals(offlineOnDisconnect, that.offlineOnDisconnect);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                targetMode,
                rangePreset,
                respectfulHunting,
                shortRangeRadius,
                longRangeRadius,
                retaliatePvp,
                retaliatePve,
                zoneLock,
                bossMode,
                assistPartyLeader,
                macroSimulation,
                zoneCentering,
                stayInPlace,
                aoeMode,
                aoeTargetLimit,
                selfSkills,
                singleDash,
                buffWhileWalking,
                stopOnMove,
                townMode,
                offlineOnDisconnect);
    }

    @Override
    public String toString() {
        return "AutoHuntSettings[targetMode=" + targetMode
                + ", rangePreset=" + rangePreset
                + ", respectfulHunting=" + respectfulHunting
                + ", shortRangeRadius=" + shortRangeRadius
                + ", longRangeRadius=" + longRangeRadius
                + ", retaliatePvp=" + retaliatePvp
                + ", retaliatePve=" + retaliatePve
                + ", zoneLock=" + zoneLock
                + ", bossMode=" + bossMode
                + ", assistPartyLeader=" + assistPartyLeader
                + ", macroSimulation=" + macroSimulation
                + ", zoneCentering=" + zoneCentering
                + ", stayInPlace=" + stayInPlace
                + ", aoeMode=" + aoeMode
                + ", aoeTargetLimit=" + aoeTargetLimit
                + ", selfSkills=" + selfSkills
                + ", singleDash=" + singleDash
                + ", buffWhileWalking=" + buffWhileWalking
                + ", stopOnMove=" + stopOnMove
                + ", townMode=" + townMode
                + ", offlineOnDisconnect=" + offlineOnDisconnect + "]";
    }

    public static final class Builder {
        private @Nullable AutoHuntTargetMode targetMode;
        private @Nullable AutoHuntRangePreset rangePreset;
        private boolean respectfulHunting;
        private @Nullable Integer shortRangeRadius;
        private @Nullable Integer longRangeRadius;
        private @Nullable Boolean retaliatePvp;
        private @Nullable Boolean retaliatePve;
        private @Nullable Boolean zoneLock;
        private @Nullable Boolean bossMode;
        private @Nullable Boolean assistPartyLeader;
        private @Nullable Boolean macroSimulation;
        private @Nullable Boolean zoneCentering;
        private @Nullable Boolean stayInPlace;
        private @Nullable AutoHuntAoeMode aoeMode;
        private @Nullable Integer aoeTargetLimit;
        private @Nullable Boolean selfSkills;
        private @Nullable Boolean singleDash;
        private @Nullable Boolean buffWhileWalking;
        private @Nullable Boolean stopOnMove;
        private @Nullable Boolean townMode;
        private @Nullable Boolean offlineOnDisconnect;

        public Builder targetMode(@Nullable AutoHuntTargetMode targetMode) {
            this.targetMode = targetMode;
            return this;
        }

        public Builder rangePreset(@Nullable AutoHuntRangePreset rangePreset) {
            this.rangePreset = rangePreset;
            return this;
        }

        public Builder respectfulHunting(boolean respectfulHunting) {
            this.respectfulHunting = respectfulHunting;
            return this;
        }

        public Builder shortRangeRadius(@Nullable Integer shortRangeRadius) {
            this.shortRangeRadius = shortRangeRadius;
            return this;
        }

        public Builder longRangeRadius(@Nullable Integer longRangeRadius) {
            this.longRangeRadius = longRangeRadius;
            return this;
        }

        public Builder retaliatePvp(@Nullable Boolean retaliatePvp) {
            this.retaliatePvp = retaliatePvp;
            return this;
        }

        public Builder retaliatePve(@Nullable Boolean retaliatePve) {
            this.retaliatePve = retaliatePve;
            return this;
        }

        public Builder zoneLock(@Nullable Boolean zoneLock) {
            this.zoneLock = zoneLock;
            return this;
        }

        public Builder bossMode(@Nullable Boolean bossMode) {
            this.bossMode = bossMode;
            return this;
        }

        public Builder assistPartyLeader(@Nullable Boolean assistPartyLeader) {
            this.assistPartyLeader = assistPartyLeader;
            return this;
        }

        public Builder macroSimulation(@Nullable Boolean macroSimulation) {
            this.macroSimulation = macroSimulation;
            return this;
        }

        public Builder zoneCentering(@Nullable Boolean zoneCentering) {
            this.zoneCentering = zoneCentering;
            return this;
        }

        public Builder stayInPlace(@Nullable Boolean stayInPlace) {
            this.stayInPlace = stayInPlace;
            return this;
        }

        public Builder aoeMode(@Nullable AutoHuntAoeMode aoeMode) {
            this.aoeMode = aoeMode;
            return this;
        }

        public Builder aoeTargetLimit(@Nullable Integer aoeTargetLimit) {
            this.aoeTargetLimit = aoeTargetLimit;
            return this;
        }

        public Builder selfSkills(@Nullable Boolean selfSkills) {
            this.selfSkills = selfSkills;
            return this;
        }

        public Builder singleDash(@Nullable Boolean singleDash) {
            this.singleDash = singleDash;
            return this;
        }

        public Builder buffWhileWalking(@Nullable Boolean buffWhileWalking) {
            this.buffWhileWalking = buffWhileWalking;
            return this;
        }

        public Builder stopOnMove(@Nullable Boolean stopOnMove) {
            this.stopOnMove = stopOnMove;
            return this;
        }

        public Builder townMode(@Nullable Boolean townMode) {
            this.townMode = townMode;
            return this;
        }

        public Builder offlineOnDisconnect(@Nullable Boolean offlineOnDisconnect) {
            this.offlineOnDisconnect = offlineOnDisconnect;
            return this;
        }

        public AutoHuntSettings build() {
            return new AutoHuntSettings(
                    targetMode,
                    rangePreset,
                    respectfulHunting,
                    shortRangeRadius,
                    longRangeRadius,
                    retaliatePvp,
                    retaliatePve,
                    zoneLock,
                    bossMode,
                    assistPartyLeader,
                    macroSimulation,
                    zoneCentering,
                    stayInPlace,
                    aoeMode,
                    aoeTargetLimit,
                    selfSkills,
                    singleDash,
                    buffWhileWalking,
                    stopOnMove,
                    townMode,
                    offlineOnDisconnect);
        }
    }
}
