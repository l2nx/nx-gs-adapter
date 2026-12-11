package app.l2nx.gs.adapter.api.spi.provider;

import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantScroll;
import java.util.Collection;
import java.util.ServiceLoader;

/**
 * Source of the enchant scrolls of the server's enchant registry for the {@code gd-sync} module, discovered via
 * {@link ServiceLoader}.
 */
public interface EnchantScrollProvider {

    /** gd-sync entity name; always {@code "enchantscroll"}. */
    String entityName();

    /**
     * Full current set, one record per scroll item template the registry holds. {@code null} means the host is not
     * ready: the burst is aborted.
     */
    Collection<EnchantScroll> snapshot();
}
