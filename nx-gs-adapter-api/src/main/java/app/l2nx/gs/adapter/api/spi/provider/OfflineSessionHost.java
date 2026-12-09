package app.l2nx.gs.adapter.api.spi.provider;

import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResult;
import app.l2nx.gs.adapter.api.spi.capability.NxAppSessions;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSession;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSessionPlacement;
import java.util.ServiceLoader;
import org.jspecify.annotations.Nullable;

/**
 * The game side of app sessions, discovered via {@link ServiceLoader}: none registered leaves the engine disabled, two
 * put it into {@code FAILED}.
 *
 * <p>The engine calls every method from an adapter IO thread and waits, so the host hops to its game thread itself.
 * Calls for one session never overlap, for different sessions they may.</p>
 */
public interface OfflineSessionHost {

    /**
     * Puts the character on the session's spot without a client, marked app-loaded and without the client-session
     * presence event (the engine publishes its own). A restore may use another free spot of the pool.
     *
     * <p>Refused or thrown: a start rolls back, a restore closes with {@code RESTORE_FAILED}. A changed type state goes
     * in the answer, not through {@link NxAppSessions#updateTypeState}.</p>
     */
    OfflineSessionPlacement placeInWorld(OfflineSession session);

    /**
     * Starts the action for a placed character; {@link OfflineSession#getTypeState()} already includes what
     * {@link #placeInWorld} returned. When the action ends on its own the host calls
     * {@link NxAppSessions#onActionEnded}.
     *
     * <p>Thrown: a start removes the character ({@link #removeFromWorld} with return) and rolls back; a restore
     * closes with {@code RESTORE_FAILED}.</p>
     */
    void startAction(OfflineSession session);

    /**
     * Also called after the host reported {@link NxAppSessions#onActionEnded}, so it must tolerate an action that
     * already stopped. A throw is logged and the end continues.
     */
    void stopAction(OfflineSession session);

    /**
     * Runs after {@link #stopAction}. {@code returnToOrigin} is true when {@code activeMs} is below
     * {@link OfflineSession#getReturnThresholdMs()}.
     *
     * <ul>
     *   <li>App-loaded character in the world: move to the origin when asked, store, remove from the world.</li>
     *   <li>Character not in the world (restore never reached it, placement failed, a login came first): only the
     *   stored location changes, to the origin when asked.</li>
     *   <li>Character played with a client is never touched. On a {@code CLIENT_LOGIN} end this runs before the host
     *   loads the live character, so the stored location is right when the client enters.</li>
     * </ul>
     *
     * <p>A throw is logged and the end continues.</p>
     */
    void removeFromWorld(OfflineSession session, boolean returnToOrigin);

    /**
     * What accrued since the last {@link #cutSessionResult} (the whole session when none), or {@code null} for no
     * result. Called once after every {@link #removeFromWorld} and on a graceful stop for a session left open; the host
     * gives the recorder up here. The character is out of the world, so this neither hops to the game thread nor waits.
     *
     * <p>Dropped for a rolled-back start and for a character {@link #placeInWorld} did not place in this JVM. A throw,
     * or a block over {@link SessionResult#MAX_JSON_BYTES}, ends the session with {@code result = null}.</p>
     */
    default @Nullable SessionResult takeSessionResult(OfflineSession session) {
        return null;
    }

    /**
     * What accrued since the previous cut or the session start, the carried block included, or {@code null} when
     * nothing did; recording goes on from empty. Called on the checkpoint interval while the character runs: the host
     * swaps the session's recorder for an empty one atomically, neither hopping to the game thread nor waiting, so a
     * change lands in exactly one block.
     *
     * <p>Not overridden: no checkpoints, and the end carries the whole session as block 1. A throw is logged and sends
     * no checkpoint, but its number stays used, so the loss shows as a gap.</p>
     */
    default @Nullable SessionResult cutSessionResult(OfflineSession session) {
        return null;
    }
}
