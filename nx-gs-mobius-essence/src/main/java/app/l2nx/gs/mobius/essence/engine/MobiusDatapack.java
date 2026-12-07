package app.l2nx.gs.mobius.essence.engine;

import org.l2jmobius.commons.threads.ThreadPool;
import org.l2jmobius.gameserver.config.ConfigLoader;
import org.l2jmobius.gameserver.data.xml.ItemData;
import org.l2jmobius.gameserver.data.xml.SkillData;
import org.l2jmobius.gameserver.data.xml.SkillTreeData;
import org.l2jmobius.gameserver.handler.ConditionHandler;
import org.l2jmobius.gameserver.handler.EffectHandler;
import org.l2jmobius.gameserver.handler.SkillConditionHandler;
import org.l2jmobius.gameserver.scripting.ScriptEngine;

/**
 * Loads the Mobius item and skill tables without a database or network. Mobius resolves config, data and scripts
 * against the working directory, so the JVM must run in {@code dist/game}.
 */
public final class MobiusDatapack {

    private static boolean loaded;

    private MobiusDatapack() {}

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        ConfigLoader.init();
        ThreadPool.init();
        ScriptEngine.getInstance();
        SkillConditionHandler.getInstance().executeScript();
        EffectHandler.getInstance().executeScript();
        HandlerParams.install();
        SkillData.getInstance();
        SkillTreeData.getInstance();
        ConditionHandler.getInstance().executeScript();
        ItemData.getInstance();
        loaded = true;
    }
}
