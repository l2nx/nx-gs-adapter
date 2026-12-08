package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import app.l2nx.gs.adapter.api.domain.world.LocationType;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A place of the {@code location} snapshot, identified by its {@code sourceKeys} (opaque, unique across the snapshot);
 * the platform keeps the place's id while any key survives. {@code parentSourceKey} is any source key of the parent,
 * {@code null} for a root. Empty {@code areas} means a marker-only place.
 */
public final class Location {

    private final List<String> sourceKeys;
    private final @Nullable String parentSourceKey;
    private final LocationType type;
    private final @Nullable String typeRaw;
    private final @Nullable Integer levelMin;
    private final @Nullable Integer levelMax;
    private final @Nullable LocationPoint marker;
    private final @Nullable LocationFloor floor;
    private final @Nullable Integer reflectionTemplateId;
    private final LocalizedText name;
    private final @Nullable LocalizedText description;
    private final List<LocationArea> areas;

    public Location(
            List<String> sourceKeys,
            @Nullable String parentSourceKey,
            LocationType type,
            @Nullable String typeRaw,
            @Nullable Integer levelMin,
            @Nullable Integer levelMax,
            @Nullable LocationPoint marker,
            @Nullable LocationFloor floor,
            @Nullable Integer reflectionTemplateId,
            LocalizedText name,
            @Nullable LocalizedText description,
            List<LocationArea> areas) {
        if (Objects.requireNonNull(sourceKeys, "sourceKeys").isEmpty()) {
            throw new IllegalArgumentException("sourceKeys must hold at least one key");
        }
        for (String key : sourceKeys) {
            if (key == null || key.isEmpty()) {
                throw new IllegalArgumentException("sourceKeys must not hold a null or empty key");
            }
        }
        if (parentSourceKey != null && parentSourceKey.isEmpty()) {
            throw new IllegalArgumentException("parentSourceKey must be null or a key, not empty");
        }
        if (typeRaw != null && typeRaw.isEmpty()) {
            throw new IllegalArgumentException("typeRaw must be null or a token, not empty");
        }
        if (levelMin != null && levelMax != null && levelMin > levelMax) {
            throw new IllegalArgumentException(
                    "levelMin must not exceed levelMax, got " + levelMin + " and " + levelMax);
        }
        this.sourceKeys = Collections.unmodifiableList(new ArrayList<String>(sourceKeys));
        this.parentSourceKey = parentSourceKey;
        this.type = Objects.requireNonNull(type, "type");
        this.typeRaw = typeRaw;
        this.levelMin = levelMin;
        this.levelMax = levelMax;
        this.marker = marker;
        this.floor = floor;
        this.reflectionTemplateId = reflectionTemplateId;
        this.name = Objects.requireNonNull(name, "name");
        this.description = description;
        this.areas = Collections.unmodifiableList(new ArrayList<LocationArea>(Objects.requireNonNull(areas, "areas")));
    }

    public List<String> getSourceKeys() {
        return sourceKeys;
    }

    public @Nullable String getParentSourceKey() {
        return parentSourceKey;
    }

    public LocationType getType() {
        return type;
    }

    public @Nullable String getTypeRaw() {
        return typeRaw;
    }

    public @Nullable Integer getLevelMin() {
        return levelMin;
    }

    public @Nullable Integer getLevelMax() {
        return levelMax;
    }

    public @Nullable LocationPoint getMarker() {
        return marker;
    }

    public @Nullable LocationFloor getFloor() {
        return floor;
    }

    public @Nullable Integer getReflectionTemplateId() {
        return reflectionTemplateId;
    }

    public LocalizedText getName() {
        return name;
    }

    public @Nullable LocalizedText getDescription() {
        return description;
    }

    public List<LocationArea> getAreas() {
        return areas;
    }

    public Builder toBuilder() {
        return new Builder()
                .sourceKeys(sourceKeys)
                .parentSourceKey(parentSourceKey)
                .type(type)
                .typeRaw(typeRaw)
                .levelMin(levelMin)
                .levelMax(levelMax)
                .marker(marker)
                .floor(floor)
                .reflectionTemplateId(reflectionTemplateId)
                .name(name)
                .description(description)
                .areas(areas);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Location)) return false;
        Location that = (Location) o;
        return sourceKeys.equals(that.sourceKeys)
                && Objects.equals(parentSourceKey, that.parentSourceKey)
                && type == that.type
                && Objects.equals(typeRaw, that.typeRaw)
                && Objects.equals(levelMin, that.levelMin)
                && Objects.equals(levelMax, that.levelMax)
                && Objects.equals(marker, that.marker)
                && Objects.equals(floor, that.floor)
                && Objects.equals(reflectionTemplateId, that.reflectionTemplateId)
                && name.equals(that.name)
                && Objects.equals(description, that.description)
                && areas.equals(that.areas);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                sourceKeys,
                parentSourceKey,
                type,
                typeRaw,
                levelMin,
                levelMax,
                marker,
                floor,
                reflectionTemplateId,
                name,
                description,
                areas);
    }

    @Override
    public String toString() {
        return "Location[sourceKeys=" + sourceKeys + ", parentSourceKey=" + parentSourceKey + ", type=" + type
                + ", typeRaw=" + typeRaw + ", levelMin=" + levelMin + ", levelMax=" + levelMax + ", marker=" + marker
                + ", floor=" + floor + ", reflectionTemplateId=" + reflectionTemplateId + ", name=" + name
                + ", areas=" + areas.size() + "]";
    }

    public static final class Builder {
        private List<String> sourceKeys;
        private @Nullable String parentSourceKey;
        private LocationType type;
        private @Nullable String typeRaw;
        private @Nullable Integer levelMin;
        private @Nullable Integer levelMax;
        private @Nullable LocationPoint marker;
        private @Nullable LocationFloor floor;
        private @Nullable Integer reflectionTemplateId;
        private LocalizedText name;
        private @Nullable LocalizedText description;
        private List<LocationArea> areas = Collections.emptyList();

        public Builder sourceKeys(List<String> sourceKeys) {
            this.sourceKeys = sourceKeys;
            return this;
        }

        public Builder parentSourceKey(@Nullable String parentSourceKey) {
            this.parentSourceKey = parentSourceKey;
            return this;
        }

        public Builder type(LocationType type) {
            this.type = type;
            return this;
        }

        public Builder typeRaw(@Nullable String typeRaw) {
            this.typeRaw = typeRaw;
            return this;
        }

        public Builder levelMin(@Nullable Integer levelMin) {
            this.levelMin = levelMin;
            return this;
        }

        public Builder levelMax(@Nullable Integer levelMax) {
            this.levelMax = levelMax;
            return this;
        }

        public Builder marker(@Nullable LocationPoint marker) {
            this.marker = marker;
            return this;
        }

        public Builder floor(@Nullable LocationFloor floor) {
            this.floor = floor;
            return this;
        }

        public Builder reflectionTemplateId(@Nullable Integer reflectionTemplateId) {
            this.reflectionTemplateId = reflectionTemplateId;
            return this;
        }

        public Builder name(LocalizedText name) {
            this.name = name;
            return this;
        }

        public Builder description(@Nullable LocalizedText description) {
            this.description = description;
            return this;
        }

        public Builder areas(List<LocationArea> areas) {
            this.areas = areas;
            return this;
        }

        public Location build() {
            return new Location(
                    sourceKeys,
                    parentSourceKey,
                    type,
                    typeRaw,
                    levelMin,
                    levelMax,
                    marker,
                    floor,
                    reflectionTemplateId,
                    name,
                    description,
                    areas);
        }
    }
}
