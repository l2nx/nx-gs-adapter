package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import app.l2nx.gs.adapter.api.kafka.sync.settings.SettingsSyncEvent;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Payload of {@link SettingsSyncEvent} with entity name {@value #ENTITY_NAME}. */
public final class AppSettings {

    public static final String ENTITY_NAME = "appsettings";

    private final @Nullable AppSessionSettings appSession;
    private final CharacterSettings character;
    private final ChatSettings chat;
    private final @Nullable AppMailSettings mail;
    private final Instant updatedAt;

    public AppSettings(
            @Nullable AppSessionSettings appSession,
            CharacterSettings character,
            ChatSettings chat,
            @Nullable AppMailSettings mail,
            Instant updatedAt) {
        this.appSession = appSession;
        this.character = Objects.requireNonNull(character, "AppSettings.character is required");
        this.chat = Objects.requireNonNull(chat, "AppSettings.chat is required");
        this.mail = mail;
        this.updatedAt = Objects.requireNonNull(updatedAt, "AppSettings.updatedAt is required");
    }

    /**
     * {@code null}: the host does not know app sessions (offline fishing, the app private store); read as none on this
     * server. The adapter's own publisher always fills it.
     */
    public @Nullable AppSessionSettings getAppSession() {
        return appSession;
    }

    public CharacterSettings getCharacter() {
        return character;
    }

    public ChatSettings getChat() {
        return chat;
    }

    /**
     * {@code null}: the host adapter predates the mail fees; read as no fee on this server. The adapter's own publisher
     * always fills it.
     */
    public @Nullable AppMailSettings getMail() {
        return mail;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .appSession(appSession)
                .character(character)
                .chat(chat)
                .mail(mail)
                .updatedAt(updatedAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppSettings)) return false;
        AppSettings that = (AppSettings) o;
        return Objects.equals(appSession, that.appSession)
                && Objects.equals(character, that.character)
                && Objects.equals(chat, that.chat)
                && Objects.equals(mail, that.mail)
                && Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(appSession, character, chat, mail, updatedAt);
    }

    @Override
    public String toString() {
        return "AppSettings[appSession=" + appSession
                + ", character=" + character
                + ", chat=" + chat
                + ", mail=" + mail
                + ", updatedAt=" + updatedAt + "]";
    }

    public static final class Builder {
        private @Nullable AppSessionSettings appSession;
        private @Nullable CharacterSettings character;
        private @Nullable ChatSettings chat;
        private @Nullable AppMailSettings mail;
        private @Nullable Instant updatedAt;

        public Builder appSession(@Nullable AppSessionSettings appSession) {
            this.appSession = appSession;
            return this;
        }

        public Builder character(CharacterSettings character) {
            this.character = character;
            return this;
        }

        public Builder chat(ChatSettings chat) {
            this.chat = chat;
            return this;
        }

        public Builder mail(@Nullable AppMailSettings mail) {
            this.mail = mail;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public AppSettings build() {
            return new AppSettings(appSession, character, chat, mail, updatedAt);
        }
    }
}
