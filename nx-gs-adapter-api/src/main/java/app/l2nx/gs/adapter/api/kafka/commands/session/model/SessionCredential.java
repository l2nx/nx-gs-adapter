package app.l2nx.gs.adapter.api.kafka.commands.session.model;

import java.util.Objects;

/**
 * Needed by an adapter that logs in as a game client; an adapter inside the game server ignores it. A secret:
 * {@link #toString()} omits {@code sealedCredential} and the platform never stores it in its command audit.
 */
public final class SessionCredential {

    private final String login;
    private final String sealedCredential;

    public SessionCredential(String login, String sealedCredential) {
        this.login = requireNonBlank(login, "login");
        this.sealedCredential = requireNonBlank(sealedCredential, "sealedCredential");
    }

    private static String requireNonBlank(String value, String field) {
        Objects.requireNonNull(value, "SessionCredential." + field + " is required");
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("SessionCredential." + field + " must not be blank");
        }
        return value;
    }

    /** Lowercased. */
    public String getLogin() {
        return login;
    }

    /** Opaque to the platform: only the executor that sealed it can open it. */
    public String getSealedCredential() {
        return sealedCredential;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SessionCredential)) return false;
        SessionCredential that = (SessionCredential) o;
        return Objects.equals(login, that.login) && Objects.equals(sealedCredential, that.sealedCredential);
    }

    @Override
    public int hashCode() {
        return Objects.hash(login, sealedCredential);
    }

    @Override
    public String toString() {
        return "SessionCredential[login=" + login + "]";
    }

    public static final class Builder {
        private String login;
        private String sealedCredential;

        public Builder login(String login) {
            this.login = login;
            return this;
        }

        public Builder sealedCredential(String sealedCredential) {
            this.sealedCredential = sealedCredential;
            return this;
        }

        public SessionCredential build() {
            return new SessionCredential(login, sealedCredential);
        }
    }
}
