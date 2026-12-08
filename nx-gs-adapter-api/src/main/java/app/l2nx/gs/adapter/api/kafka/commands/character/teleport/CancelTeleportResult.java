package app.l2nx.gs.adapter.api.kafka.commands.character.teleport;

/**
 * {@code cancelled = false} is a success, not an error: no teleport of the character was being cast (arrived, refused,
 * not cast yet, not in the world), and nothing was sent to the game.
 */
public final class CancelTeleportResult {

    private final boolean cancelled;

    public CancelTeleportResult(boolean cancelled) {
        this.cancelled = cancelled;
    }

    /** {@code true}: a teleport cast was aborted, and the pending teleport answers {@code CAST_CANCELLED}. */
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CancelTeleportResult)) return false;
        return cancelled == ((CancelTeleportResult) o).cancelled;
    }

    @Override
    public int hashCode() {
        return Boolean.hashCode(cancelled);
    }

    @Override
    public String toString() {
        return "CancelTeleportResult[cancelled=" + cancelled + "]";
    }
}
