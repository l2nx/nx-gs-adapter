package app.l2nx.gs.adapter.api.kafka.commands.session;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.session.model.SessionCredential;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Publishes a {@code CharacterDbDto} per character of account {@code login} on this server, then replies with their
 * ids. Read-only, so no idempotency key. Refusals as on {@link StartSessionCommand}, minus {@code ALREADY_ACTIVE}.
 */
public final class SyncAccountCharactersCommand implements OwnerVerified, NxCommand<SyncAccountCharactersResult> {

    private final String login;
    private final @Nullable SessionCredential credential;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public SyncAccountCharactersCommand(
            String login,
            @Nullable SessionCredential credential,
            boolean ownerVerified,
            Instant deadline,
            CommandInitiator initiator) {
        Objects.requireNonNull(login, "login");
        if (login.trim().isEmpty()) {
            throw new IllegalArgumentException("login must not be blank");
        }
        if (credential != null && !credential.getLogin().equals(login)) {
            throw new IllegalArgumentException("credential.login must equal login");
        }
        this.login = login;
        this.credential = credential;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    /** Game account login, lowercased. */
    public String getLogin() {
        return login;
    }

    /** {@code null} for an adapter that does not log in as a game client. */
    public @Nullable SessionCredential getCredential() {
        return credential;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    public Instant getDeadline() {
        return deadline;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .login(login)
                .credential(credential)
                .ownerVerified(ownerVerified)
                .deadline(deadline)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SyncAccountCharactersCommand)) return false;
        SyncAccountCharactersCommand that = (SyncAccountCharactersCommand) o;
        return ownerVerified == that.ownerVerified
                && Objects.equals(login, that.login)
                && Objects.equals(credential, that.credential)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(login, credential, ownerVerified, deadline, initiator);
    }

    @Override
    public String toString() {
        return "SyncAccountCharactersCommand[login=" + login
                + ", credential=" + credential
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private String login;
        private @Nullable SessionCredential credential;
        private boolean ownerVerified;
        private Instant deadline;
        private CommandInitiator initiator;

        public Builder login(String login) {
            this.login = login;
            return this;
        }

        public Builder credential(@Nullable SessionCredential credential) {
            this.credential = credential;
            return this;
        }

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder deadline(Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder initiator(CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public SyncAccountCharactersCommand build() {
            return new SyncAccountCharactersCommand(login, credential, ownerVerified, deadline, initiator);
        }
    }
}
