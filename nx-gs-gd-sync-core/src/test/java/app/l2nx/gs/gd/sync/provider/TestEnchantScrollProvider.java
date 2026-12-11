package app.l2nx.gs.gd.sync.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantScroll;
import app.l2nx.gs.adapter.api.spi.provider.EnchantScrollProvider;
import java.util.Collection;
import java.util.Collections;

public final class TestEnchantScrollProvider implements EnchantScrollProvider {

    public static volatile Collection<EnchantScroll> snapshot = Collections.emptyList();

    @Override
    public String entityName() {
        return "enchantscroll";
    }

    @Override
    public Collection<EnchantScroll> snapshot() {
        return snapshot;
    }
}
