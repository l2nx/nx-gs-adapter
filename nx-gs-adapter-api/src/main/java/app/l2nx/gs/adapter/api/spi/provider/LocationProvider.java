package app.l2nx.gs.adapter.api.spi.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.location.Location;
import java.util.Collection;
import java.util.ServiceLoader;
import org.jspecify.annotations.Nullable;

/**
 * World places catalog for {@code gd-sync}, discovered via {@link ServiceLoader}. The platform applies the snapshot
 * whole: a place missing from it is removed.
 */
public interface LocationProvider {

    /** gd-sync entity name; always {@code "location"}. */
    String entityName();

    /**
     * Every place the host serves, parents and children in one set. {@code null} means the host is not ready: the burst
     * is aborted.
     */
    @Nullable
    Collection<Location> snapshot();
}
