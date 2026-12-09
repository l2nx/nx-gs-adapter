package app.l2nx.gs.adapter.api.kafka.events.character.result;

import app.l2nx.gs.adapter.api.domain.character.ExperienceSource;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Experience and SP of one {@code (source, sourceNpcId)} of a session block; both values are signed. What no
 * {@link ExperienceSource} explains travels with {@code source = null}, one row per raw {@code process} token.
 */
public final class SessionResultExperience {

    private final @Nullable ExperienceSource source;
    private final @Nullable Long sourceNpcId;
    private final long exp;
    private final long sp;
    private final @Nullable String process;

    public SessionResultExperience(
            @Nullable ExperienceSource source,
            @Nullable Long sourceNpcId,
            long exp,
            long sp,
            @Nullable String process) {
        String token = SessionResultText.blankToNull(process);
        if (source == null && token == null) {
            throw new IllegalArgumentException("SessionResultExperience needs a source or a non-blank process");
        }
        this.source = source;
        this.sourceNpcId = sourceNpcId;
        this.exp = exp;
        this.sp = sp;
        this.process = token;
    }

    public @Nullable ExperienceSource getSource() {
        return source;
    }

    public @Nullable Long getSourceNpcId() {
        return sourceNpcId;
    }

    public long getExp() {
        return exp;
    }

    public long getSp() {
        return sp;
    }

    /** The engine's raw token; required without a source. */
    public @Nullable String getProcess() {
        return process;
    }

    public Builder toBuilder() {
        return new Builder()
                .source(source)
                .sourceNpcId(sourceNpcId)
                .exp(exp)
                .sp(sp)
                .process(process);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SessionResultExperience)) return false;
        SessionResultExperience that = (SessionResultExperience) o;
        return exp == that.exp
                && sp == that.sp
                && source == that.source
                && Objects.equals(sourceNpcId, that.sourceNpcId)
                && Objects.equals(process, that.process);
    }

    @Override
    public int hashCode() {
        return Objects.hash(source, sourceNpcId, exp, sp, process);
    }

    @Override
    public String toString() {
        return "SessionResultExperience[source=" + source
                + ", sourceNpcId=" + sourceNpcId
                + ", exp=" + exp
                + ", sp=" + sp
                + ", process=" + process + "]";
    }

    public static final class Builder {
        private @Nullable ExperienceSource source;
        private @Nullable Long sourceNpcId;
        private long exp;
        private long sp;
        private @Nullable String process;

        public Builder source(@Nullable ExperienceSource source) {
            this.source = source;
            return this;
        }

        public Builder sourceNpcId(@Nullable Long sourceNpcId) {
            this.sourceNpcId = sourceNpcId;
            return this;
        }

        public Builder exp(long exp) {
            this.exp = exp;
            return this;
        }

        public Builder sp(long sp) {
            this.sp = sp;
            return this;
        }

        public Builder process(@Nullable String process) {
            this.process = process;
            return this;
        }

        public SessionResultExperience build() {
            return new SessionResultExperience(source, sourceNpcId, exp, sp, process);
        }
    }
}
