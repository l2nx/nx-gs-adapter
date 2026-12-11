package app.l2nx.gs.adapter.api.spi.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantSupportItem;
import java.util.Collection;
import java.util.ServiceLoader;

/**
 * Source of the enchant support items of the server's enchant registry for the {@code gd-sync} module, discovered via
 * {@link ServiceLoader}.
 */
public interface EnchantSupportItemProvider {

    /** gd-sync entity name; always {@code "enchantsupportitem"}. */
    String entityName();

    /**
     * Full current set, one record per support item template the registry holds. {@code null} means the host is not
     * ready: the burst is aborted.
     */
    Collection<EnchantSupportItem> snapshot();
}
