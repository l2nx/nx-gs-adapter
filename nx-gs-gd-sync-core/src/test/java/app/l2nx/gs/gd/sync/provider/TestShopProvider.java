package app.l2nx.gs.gd.sync.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.Shop;
import app.l2nx.gs.adapter.api.spi.provider.ShopProvider;
import java.util.Collection;
import java.util.Collections;

public final class TestShopProvider implements ShopProvider {

    public static volatile Collection<Shop> snapshot = Collections.emptyList();

    @Override
    public String entityName() {
        return "shop";
    }

    @Override
    public Collection<Shop> snapshot() {
        return snapshot;
    }
}
