package app.l2nx.gs.adapter.api.spi.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.Shop;
import java.util.Collection;

public interface ShopProvider {

    /** gd-sync entity name; always {@code "shop"}. */
    String entityName();

    /**
     * Full current set; empty only when the server has no shops. {@code null} means the host is not ready: the burst is
     * aborted.
     */
    Collection<Shop> snapshot();
}
