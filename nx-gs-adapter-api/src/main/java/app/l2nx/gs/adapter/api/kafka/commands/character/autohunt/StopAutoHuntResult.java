package app.l2nx.gs.adapter.api.kafka.commands.character.autohunt;

import app.l2nx.gs.adapter.api.kafka.sync.db.character.AutoHuntDbDto;
import java.util.Objects;

/** The state after the stop; {@code stopped = false} is a success with the unchanged state. */
public final class StopAutoHuntResult {

    private final AutoHuntDbDto state;
    private final boolean stopped;

    public StopAutoHuntResult(AutoHuntDbDto state, boolean stopped) {
        this.state = Objects.requireNonNull(state, "state");
        this.stopped = stopped;
    }

    public AutoHuntDbDto getState() {
        return state;
    }

    public boolean isStopped() {
        return stopped;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StopAutoHuntResult)) return false;
        StopAutoHuntResult that = (StopAutoHuntResult) o;
        return stopped == that.stopped && Objects.equals(state, that.state);
    }

    @Override
    public int hashCode() {
        return Objects.hash(state, stopped);
    }

    @Override
    public String toString() {
        return "StopAutoHuntResult[state=" + state + ", stopped=" + stopped + "]";
    }
}
