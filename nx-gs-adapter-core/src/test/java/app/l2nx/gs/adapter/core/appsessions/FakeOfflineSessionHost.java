package app.l2nx.gs.adapter.core.appsessions;

import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResult;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSession;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSessionPlacement;
import app.l2nx.gs.adapter.api.spi.provider.OfflineSessionHost;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

/** Records every call as {@code "<method>:<sessionId>[:<flag>]"}; placement and failures are scriptable. */
final class FakeOfflineSessionHost implements OfflineSessionHost {

    final List<String> calls = new ArrayList<String>();
    final List<OfflineSession> removed = new ArrayList<OfflineSession>();
    final List<Boolean> returnFlags = new ArrayList<Boolean>();
    Function<OfflineSession, OfflineSessionPlacement> placement = s -> OfflineSessionPlacement.placed(s.getSpotId());
    boolean failStartAction;
    final List<OfflineSession> startedSessions = new ArrayList<OfflineSession>();
    Consumer<OfflineSession> onStartAction = s -> {};
    /** When set, {@code removeFromWorld} blocks until it opens (at most 10 s), like a busy game thread. */
    volatile CountDownLatch removeGate;
    /** What {@code takeSessionResult} answers; a throwing function simulates a failing recorder. */
    Function<OfflineSession, SessionResult> sessionResult = s -> null;
    /** What {@code cutSessionResult} answers; a throwing function simulates a failing recorder. */
    Function<OfflineSession, SessionResult> cut = s -> null;

    final List<OfflineSession> placedSessions = new ArrayList<OfflineSession>();
    /** When set, {@code placeInWorld} reports through {@link #placeEntered} and blocks until this opens. */
    volatile CountDownLatch placeGate;

    volatile CountDownLatch placeEntered;

    @Override
    public OfflineSessionPlacement placeInWorld(OfflineSession session) {
        CountDownLatch gate = placeGate;
        if (gate != null) {
            placeEntered.countDown();
            try {
                gate.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return place(session);
    }

    private synchronized OfflineSessionPlacement place(OfflineSession session) {
        calls.add("place:" + session.getId());
        placedSessions.add(session);
        return placement.apply(session);
    }

    @Override
    public synchronized void startAction(OfflineSession session) {
        calls.add("startAction:" + session.getId());
        startedSessions.add(session);
        if (failStartAction) {
            throw new IllegalStateException("simulated action failure");
        }
        onStartAction.accept(session);
    }

    @Override
    public synchronized void stopAction(OfflineSession session) {
        calls.add("stopAction:" + session.getId());
    }

    @Override
    public void removeFromWorld(OfflineSession session, boolean returnToOrigin) {
        CountDownLatch gate = removeGate;
        if (gate != null) {
            try {
                gate.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        record(session, returnToOrigin);
    }

    @Override
    public synchronized SessionResult takeSessionResult(OfflineSession session) {
        calls.add("takeResult:" + session.getId());
        return sessionResult.apply(session);
    }

    @Override
    public synchronized SessionResult cutSessionResult(OfflineSession session) {
        calls.add("cut:" + session.getId());
        return cut.apply(session);
    }

    private synchronized void record(OfflineSession session, boolean returnToOrigin) {
        calls.add("remove:" + session.getId() + ":" + returnToOrigin);
        removed.add(session);
        returnFlags.add(returnToOrigin);
    }

    synchronized boolean called(String prefix) {
        for (String call : calls) {
            if (call.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
