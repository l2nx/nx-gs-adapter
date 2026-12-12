package app.l2nx.gs.gd.sync.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.attribute.AttributeStone;
import app.l2nx.gs.adapter.api.spi.provider.AttributeStoneProvider;
import java.util.Collection;
import java.util.Collections;

public final class TestAttributeStoneProvider implements AttributeStoneProvider {

    public static volatile Collection<AttributeStone> snapshot = Collections.emptyList();

    @Override
    public String entityName() {
        return "attributestone";
    }

    @Override
    public Collection<AttributeStone> snapshot() {
        return snapshot;
    }
}
