package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Immutable typed snapshot of {@code l2nx-app.properties}: key {@code app.session.fishing.start-cooldown-minutes}
 * is {@code appSession().fishing().startCooldownMinutes()}. Ranges and cross-key rules are enforced on build.
 */
public final class AppRules {

    private static final Pattern SPOT_POOL_NAME = Pattern.compile("[a-z0-9_]{1,32}");

    // after the pattern: building it validates against it
    private static final AppRules DEFAULTS = new Builder(
                    new AppSessionRules.Builder(),
                    new CharacterRules.Builder(),
                    new ChatRules.Builder(),
                    new MailRules.Builder())
            .build();

    private final AppSessionRules appSession;
    private final CharacterRules character;
    private final ChatRules chat;
    private final MailRules mail;

    private AppRules(AppSessionRules appSession, CharacterRules character, ChatRules chat, MailRules mail) {
        this.appSession = appSession;
        this.character = character;
        this.chat = chat;
        this.mail = mail;
    }

    public static boolean isSpotPoolName(String name) {
        return SPOT_POOL_NAME.matcher(name).matches();
    }

    /** A frozen copy of a list of item or NPC template ids: every one positive, none repeated. */
    static List<Long> templateIds(String path, List<Long> ids) {
        Objects.requireNonNull(ids, "AppRules." + path + " is required");
        Set<Long> seen = new HashSet<Long>();
        for (Long id : ids) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException("AppRules." + path + ": every id must be positive: " + id);
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("AppRules." + path + ": " + id + " is listed twice");
            }
        }
        return Collections.unmodifiableList(new ArrayList<Long>(ids));
    }

    /** The values of a server without a file, or with a file that never passed validation: every feature off. */
    public static AppRules defaults() {
        return DEFAULTS;
    }

    public AppSessionRules appSession() {
        return appSession;
    }

    public CharacterRules character() {
        return character;
    }

    public ChatRules chat() {
        return chat;
    }

    public MailRules mail() {
        return mail;
    }

    public Builder toBuilder() {
        return new Builder(appSession.toBuilder(), character.toBuilder(), chat.toBuilder(), mail.toBuilder());
    }

    public static Builder builder() {
        return DEFAULTS.toBuilder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppRules)) return false;
        AppRules that = (AppRules) o;
        return appSession.equals(that.appSession)
                && character.equals(that.character)
                && chat.equals(that.chat)
                && mail.equals(that.mail);
    }

    @Override
    public int hashCode() {
        return Objects.hash(appSession, character, chat, mail);
    }

    @Override
    public String toString() {
        return "AppRules[appSession=" + appSession + ", character=" + character + ", chat=" + chat + ", mail=" + mail
                + "]";
    }

    public static final class Builder {
        private final AppSessionRules.Builder appSession;
        private final CharacterRules.Builder character;
        private final ChatRules.Builder chat;
        private final MailRules.Builder mail;

        private Builder(
                AppSessionRules.Builder appSession,
                CharacterRules.Builder character,
                ChatRules.Builder chat,
                MailRules.Builder mail) {
            this.appSession = appSession;
            this.character = character;
            this.chat = chat;
            this.mail = mail;
        }

        public Builder appSession(Consumer<AppSessionRules.Builder> change) {
            change.accept(appSession);
            return this;
        }

        public Builder character(Consumer<CharacterRules.Builder> change) {
            change.accept(character);
            return this;
        }

        public Builder chat(Consumer<ChatRules.Builder> change) {
            change.accept(chat);
            return this;
        }

        public Builder mail(Consumer<MailRules.Builder> change) {
            change.accept(mail);
            return this;
        }

        /** @throws IllegalArgumentException a value outside its range or a broken cross-key rule */
        public AppRules build() {
            return new AppRules(appSession.build(), character.build(), chat.build(), mail.build());
        }
    }

    /** An inclusive range of an int key; {@link #max()} {@link Integer#MAX_VALUE} means no upper bound. */
    public static final class Range {
        private final int min;
        private final int max;

        private Range(int min, int max) {
            this.min = min;
            this.max = max;
        }

        static Range between(int min, int max) {
            return new Range(min, max);
        }

        static Range atLeast(int min) {
            return new Range(min, Integer.MAX_VALUE);
        }

        public int min() {
            return min;
        }

        public int max() {
            return max;
        }

        public boolean bounded() {
            return max != Integer.MAX_VALUE;
        }

        public boolean contains(int value) {
            return value >= min && value <= max;
        }

        @Override
        public String toString() {
            return bounded() ? min + ".." + max : ">= " + min;
        }

        /** @param path the getter path under {@link AppRules}, such as {@code appSession.fishing.floatDistance} */
        void check(String path, int value) {
            if (!contains(value)) {
                throw new IllegalArgumentException("AppRules." + path + " out of range " + this + ": " + value);
            }
        }
    }
}
