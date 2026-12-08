package app.l2nx.gs.gd.sync.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.location.Location;
import app.l2nx.gs.adapter.api.spi.provider.LocationProvider;
import java.util.Collection;
import java.util.Collections;

public final class TestLocationProvider implements LocationProvider {

    public static volatile Collection<Location> snapshot = Collections.emptyList();

    @Override
    public String entityName() {
        return "location";
    }

    @Override
    public Collection<Location> snapshot() {
        return snapshot;
    }
}
