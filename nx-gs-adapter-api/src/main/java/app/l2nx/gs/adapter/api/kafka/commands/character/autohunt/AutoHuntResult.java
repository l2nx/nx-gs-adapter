package app.l2nx.gs.adapter.api.kafka.commands.character.autohunt;

import app.l2nx.gs.adapter.api.kafka.sync.db.character.AutoHuntDbDto;
import java.util.Objects;

/** The state the game confirmed after the command; the game may rewrite a value the command set. */
public final class AutoHuntResult {

    private final AutoHuntDbDto state;

    public AutoHuntResult(AutoHuntDbDto state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    public AutoHuntDbDto getState() {
        return state;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutoHuntResult)) return false;
        return Objects.equals(state, ((AutoHuntResult) o).state);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(state);
    }

    @Override
    public String toString() {
        return "AutoHuntResult[state=" + state + "]";
    }
}
