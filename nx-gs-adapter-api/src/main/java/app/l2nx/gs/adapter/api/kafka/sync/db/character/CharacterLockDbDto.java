package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import app.l2nx.gs.adapter.api.domain.character.CharacterLockType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One element of {@link CharacterDbDto#getLocks()}. Only in-effect locks are emitted.
 */
public final class CharacterLockDbDto {

    private final CharacterLockType lockType;
    private final @Nullable String lockValue;

    public CharacterLockDbDto(CharacterLockType lockType, @Nullable String lockValue) {
        this.lockType = Objects.requireNonNull(lockType, "lockType");
        this.lockValue = lockValue;
    }

    public CharacterLockType getLockType() {
        return lockType;
    }

    /** The bound datum of {@link #getLockType()}; null when the host gives none. */
    public @Nullable String getLockValue() {
        return lockValue;
    }

    public Builder toBuilder() {
        return new Builder().lockType(lockType).lockValue(lockValue);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterLockDbDto)) return false;
        CharacterLockDbDto that = (CharacterLockDbDto) o;
        return lockType == that.lockType && Objects.equals(lockValue, that.lockValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(lockType, lockValue);
    }

    @Override
    public String toString() {
        return "CharacterLockDbDto[lockType=" + lockType + ", lockValue=" + lockValue + "]";
    }

    public static final class Builder {
        private @Nullable CharacterLockType lockType;
        private @Nullable String lockValue;

        public Builder lockType(CharacterLockType lockType) {
            this.lockType = lockType;
            return this;
        }

        public Builder lockValue(@Nullable String lockValue) {
            this.lockValue = lockValue;
            return this;
        }

        public CharacterLockDbDto build() {
            return new CharacterLockDbDto(lockType, lockValue);
        }
    }
}
