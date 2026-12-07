package app.l2nx.gs.mobius.essence.export;

import app.l2nx.gs.gd.sync.GameDataSender;

interface CatalogTarget extends GameDataSender, AutoCloseable {

    /** Waits for every record handed over so far and throws if any of them was not written. */
    void finish() throws Exception;

    @Override
    void close();
}
