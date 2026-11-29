package app.l2nx.gs.adapter.api.spi.model.appsettings;

import app.l2nx.gs.adapter.api.kafka.events.chat.model.ChatChannel;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class ChatRules {

    private final boolean enabled;
    private final Set<ChatChannel> onlineSendChannels;
    private final Set<ChatChannel> offlineSendChannels;

    private ChatRules(Builder b) {
        requireChannels("onlineSendChannels", b.onlineSendChannels, false);
        requireChannels("offlineSendChannels", b.offlineSendChannels, true);
        this.enabled = b.enabled;
        this.onlineSendChannels = frozen(b.onlineSendChannels);
        this.offlineSendChannels = frozen(b.offlineSendChannels);
    }

    private static void requireChannels(String property, Set<ChatChannel> channels, boolean offline) {
        Objects.requireNonNull(channels, "AppRules.chat." + property + " is required");
        for (ChatChannel channel : channels) {
            if (channel == null) {
                throw new IllegalArgumentException("AppRules.chat." + property + " must not contain null");
            }
            if (offline ? !channel.sendableOffline() : !channel.sendableFromApp()) {
                throw new IllegalArgumentException("AppRules.chat." + property + ": " + channel
                        + " is not sendable from the app" + (offline ? " while out of game" : ""));
            }
        }
    }

    private static Set<ChatChannel> frozen(Set<ChatChannel> channels) {
        return channels.isEmpty()
                ? Collections.<ChatChannel>emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(channels));
    }

    private static Set<ChatChannel> sendable(boolean offline) {
        Set<ChatChannel> channels = EnumSet.noneOf(ChatChannel.class);
        for (ChatChannel channel : ChatChannel.values()) {
            if (offline ? channel.sendableOffline() : channel.sendableFromApp()) {
                channels.add(channel);
            }
        }
        return channels;
    }

    /**
     * {@code false} publishes no game chat to the platform and refuses every send from a character; lines without a
     * character (announcements, staff personas) are not chat with the app and still go out.
     */
    public boolean enabled() {
        return enabled;
    }

    /**
     * Channels the app may send to while the character is in game, each {@link ChatChannel#sendableFromApp() sendable
     * from the app}; empty: read-only in that state.
     */
    public Set<ChatChannel> onlineSendChannels() {
        return onlineSendChannels;
    }

    /**
     * Channels the app may send to while the character is out of game; empty: read-only in that state. Only channels
     * that are {@link ChatChannel#sendableOffline() sendable offline}.
     */
    public Set<ChatChannel> offlineSendChannels() {
        return offlineSendChannels;
    }

    Builder toBuilder() {
        return new Builder()
                .enabled(enabled)
                .onlineSendChannels(onlineSendChannels)
                .offlineSendChannels(offlineSendChannels);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChatRules)) return false;
        ChatRules that = (ChatRules) o;
        return enabled == that.enabled
                && onlineSendChannels.equals(that.onlineSendChannels)
                && offlineSendChannels.equals(that.offlineSendChannels);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, onlineSendChannels, offlineSendChannels);
    }

    @Override
    public String toString() {
        return "ChatRules[enabled=" + enabled
                + ", onlineSendChannels=" + onlineSendChannels
                + ", offlineSendChannels=" + offlineSendChannels + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private Set<ChatChannel> onlineSendChannels = sendable(false);
        private Set<ChatChannel> offlineSendChannels = sendable(true);

        Builder() {}

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder onlineSendChannels(Set<ChatChannel> onlineSendChannels) {
            this.onlineSendChannels = onlineSendChannels;
            return this;
        }

        public Builder offlineSendChannels(Set<ChatChannel> offlineSendChannels) {
            this.offlineSendChannels = offlineSendChannels;
            return this;
        }

        ChatRules build() {
            return new ChatRules(this);
        }
    }
}
