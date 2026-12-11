package app.l2nx.gs.gd.sync.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantSupportItem;
import app.l2nx.gs.adapter.api.spi.provider.EnchantSupportItemProvider;
import java.util.Collection;
import java.util.Collections;

public final class TestEnchantSupportItemProvider implements EnchantSupportItemProvider {

    public static volatile Collection<EnchantSupportItem> snapshot = Collections.emptyList();

    @Override
    public String entityName() {
        return "enchantsupportitem";
    }

    @Override
    public Collection<EnchantSupportItem> snapshot() {
        return snapshot;
    }
}
