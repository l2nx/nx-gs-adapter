package app.l2nx.gs.adapter.api.kafka.events.character;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.LogoutReason;
import app.l2nx.gs.adapter.api.kafka.events.character.model.SessionSource;
import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResult;
import java.util.*;
import org.jspecify.annotations.Nullable;

/**
 * One event per session start ({@code online=true}) or end; {@code eventId} is a UUIDv7 carrying {@code occurredAt},
 * {@code characterId} is the partition key. Gson and Jackson may bypass the constructor, so a consumer re-checks what
 * it depends on.
 */
public final class CharacterPresenceEvent {

    private final UUID eventId;
    private final long characterId;
    private final boolean online;
    private final SessionSource source;
    private final @Nullable ActivityType activity;
    private final boolean resumed;
    private final @Nullable LogoutReason logoutReason;
    private final @Nullable UUID sessionId;
    private final @Nullable String accountName;
    private final @Nullable String ip;
    private final @Nullable String hwid;
    private final @Nullable Map<String, String> metadata;
    private final @Nullable SessionResult result;
    private final @Nullable Integer resultSequence;
    private final @Nullable ActivityType resultActivity;

    public CharacterPresenceEvent(
            UUID eventId,
            long characterId,
            boolean online,
            SessionSource source,
            @Nullable ActivityType activity,
            boolean resumed,
            @Nullable LogoutReason logoutReason,
            @Nullable UUID sessionId,
            @Nullable String accountName,
            @Nullable String ip,
            @Nullable String hwid,
            @Nullable Map<String, String> metadata,
            @Nullable SessionResult result,
            @Nullable Integer resultSequence,
            @Nullable ActivityType resultActivity) {
        this.eventId = Objects.requireNonNull(eventId, "CharacterPresenceEvent.eventId is required");
        this.source = Objects.requireNonNull(source, "CharacterPresenceEvent.source is required");
        if (source == SessionSource.APP
                && activity != ActivityType.OFFLINE_FISHING
                && activity != ActivityType.OFFLINE_TRADE) {
            throw new IllegalArgumentException(
                    "CharacterPresenceEvent.activity with source APP is required: OFFLINE_FISHING or OFFLINE_TRADE");
        }
        if (source == SessionSource.CLIENT
                && activity != null
                && activity != ActivityType.OFFLINE_TRADE
                && activity != ActivityType.OFFLINE_AUTO_HUNT) {
            throw new IllegalArgumentException(
                    "CharacterPresenceEvent.activity with source CLIENT is only OFFLINE_TRADE or OFFLINE_AUTO_HUNT");
        }
        if (source == SessionSource.HEADLESS && activity != null) {
            throw new IllegalArgumentException("CharacterPresenceEvent.activity is not allowed with source HEADLESS");
        }
        if (resumed && !(online && source == SessionSource.APP)) {
            throw new IllegalArgumentException(
                    "CharacterPresenceEvent.resumed is only allowed on an online=true event with source APP");
        }
        if (!online && logoutReason == null) {
            throw new IllegalArgumentException("CharacterPresenceEvent.logoutReason is required when online is false");
        }
        if (online && logoutReason != null) {
            throw new IllegalArgumentException(
                    "CharacterPresenceEvent.logoutReason is only allowed when online is false");
        }
        if (online && result != null) {
            throw new IllegalArgumentException("CharacterPresenceEvent.result is only allowed when online is false");
        }
        if ((result == null) != (resultSequence == null)) {
            throw new IllegalArgumentException("CharacterPresenceEvent.resultSequence is set exactly with result");
        }
        if (resultSequence != null && resultSequence < 1) {
            throw new IllegalArgumentException(
                    "CharacterPresenceEvent.resultSequence must be at least 1, got " + resultSequence);
        }
        if (result == null && resultActivity != null) {
            throw new IllegalArgumentException("CharacterPresenceEvent.resultActivity is only allowed with result");
        }
        this.characterId = characterId;
        this.online = online;
        this.activity = activity;
        this.resumed = resumed;
        this.logoutReason = logoutReason;
        this.sessionId = sessionId;
        this.accountName = accountName;
        this.ip = ip;
        this.hwid = hwid;
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
        this.result = result;
        this.resultSequence = resultSequence;
        this.resultActivity = resultActivity;
    }

    public UUID getEventId() {
        return eventId;
    }

    public long getCharacterId() {
        return characterId;
    }

    public boolean isOnline() {
        return online;
    }

    public SessionSource getSource() {
        return source;
    }

    public @Nullable ActivityType getActivity() {
        return activity;
    }

    public boolean isResumed() {
        return resumed;
    }

    public @Nullable LogoutReason getLogoutReason() {
        return logoutReason;
    }

    /** A start and its end carry the same id; {@code null} on builds that do not emit it, and the end time stays unset. */
    public @Nullable UUID getSessionId() {
        return sessionId;
    }

    public @Nullable String getAccountName() {
        return accountName;
    }

    public @Nullable String getIp() {
        return ip;
    }

    /** Only on cores with HWID tracking. */
    public @Nullable String getHwid() {
        return hwid;
    }

    /** Open map; consumers ignore unknown keys. */
    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    /**
     * The session's last block, what accrued since the last {@link SessionResultCheckpointEvent}, with empty sections
     * when nothing did; {@code null} when unknown. A close of a character not placed in this JVM carries the block the
     * last graceful stop stored.
     */
    public @Nullable SessionResult getResult() {
        return result;
    }

    public @Nullable Integer getResultSequence() {
        return resultSequence;
    }

    /** The block's {@code ActivityType.primaryOf}; {@code null} with a result: no activity ran during the block. */
    public @Nullable ActivityType getResultActivity() {
        return resultActivity;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .characterId(characterId)
                .online(online)
                .source(source)
                .activity(activity)
                .resumed(resumed)
                .logoutReason(logoutReason)
                .sessionId(sessionId)
                .accountName(accountName)
                .ip(ip)
                .hwid(hwid)
                .metadata(metadata)
                .result(result)
                .resultSequence(resultSequence)
                .resultActivity(resultActivity);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterPresenceEvent)) return false;
        CharacterPresenceEvent that = (CharacterPresenceEvent) o;
        return characterId == that.characterId
                && online == that.online
                && resumed == that.resumed
                && eventId.equals(that.eventId)
                && source == that.source
                && activity == that.activity
                && logoutReason == that.logoutReason
                && Objects.equals(sessionId, that.sessionId)
                && Objects.equals(accountName, that.accountName)
                && Objects.equals(ip, that.ip)
                && Objects.equals(hwid, that.hwid)
                && Objects.equals(metadata, that.metadata)
                && Objects.equals(result, that.result)
                && Objects.equals(resultSequence, that.resultSequence)
                && resultActivity == that.resultActivity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                eventId,
                characterId,
                online,
                source,
                activity,
                resumed,
                logoutReason,
                sessionId,
                accountName,
                ip,
                hwid,
                metadata,
                result,
                resultSequence,
                resultActivity);
    }

    @Override
    public String toString() {
        return "CharacterPresenceEvent[eventId=" + eventId
                + ", characterId=" + characterId
                + ", online=" + online
                + ", source=" + source
                + ", activity=" + activity
                + ", resumed=" + resumed
                + ", logoutReason=" + logoutReason
                + ", sessionId=" + sessionId
                + ", accountName=" + accountName
                + ", ip=" + ip
                + ", hwid=" + hwid
                + ", metadata=" + metadata
                + ", result=" + result
                + ", resultSequence=" + resultSequence
                + ", resultActivity=" + resultActivity + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private long characterId;
        private boolean online;
        private @Nullable SessionSource source;
        private @Nullable ActivityType activity;
        private boolean resumed;
        private @Nullable LogoutReason logoutReason;
        private @Nullable UUID sessionId;
        private @Nullable String accountName;
        private @Nullable String ip;
        private @Nullable String hwid;
        private @Nullable Map<String, String> metadata;
        private @Nullable SessionResult result;
        private @Nullable Integer resultSequence;
        private @Nullable ActivityType resultActivity;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder online(boolean online) {
            this.online = online;
            return this;
        }

        public Builder source(SessionSource source) {
            this.source = source;
            return this;
        }

        public Builder activity(@Nullable ActivityType activity) {
            this.activity = activity;
            return this;
        }

        public Builder resumed(boolean resumed) {
            this.resumed = resumed;
            return this;
        }

        public Builder logoutReason(@Nullable LogoutReason logoutReason) {
            this.logoutReason = logoutReason;
            return this;
        }

        public Builder sessionId(@Nullable UUID sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        public Builder accountName(@Nullable String accountName) {
            this.accountName = accountName;
            return this;
        }

        public Builder ip(@Nullable String ip) {
            this.ip = ip;
            return this;
        }

        public Builder hwid(@Nullable String hwid) {
            this.hwid = hwid;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public Builder result(@Nullable SessionResult result) {
            this.result = result;
            return this;
        }

        public Builder resultSequence(@Nullable Integer resultSequence) {
            this.resultSequence = resultSequence;
            return this;
        }

        public Builder resultActivity(@Nullable ActivityType resultActivity) {
            this.resultActivity = resultActivity;
            return this;
        }

        public CharacterPresenceEvent build() {
            return new CharacterPresenceEvent(
                    eventId,
                    characterId,
                    online,
                    source,
                    activity,
                    resumed,
                    logoutReason,
                    sessionId,
                    accountName,
                    ip,
                    hwid,
                    metadata,
                    result,
                    resultSequence,
                    resultActivity);
        }
    }
}
