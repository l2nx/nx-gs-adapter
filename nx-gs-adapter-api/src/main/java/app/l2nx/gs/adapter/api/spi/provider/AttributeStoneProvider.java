package app.l2nx.gs.adapter.api.spi.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.attribute.AttributeStone;
import java.util.Collection;
import java.util.ServiceLoader;

/**
 * Attribute stone registry source for {@code gd-sync}, discovered via {@link ServiceLoader}.
 */
public interface AttributeStoneProvider {

    /** gd-sync entity name; always {@code "attributestone"}. */
    String entityName();

    /**
     * Full current set; empty only when the server has no attribute stones. {@code null} means the host is not ready:
     * the burst is aborted.
     */
    Collection<AttributeStone> snapshot();
}
