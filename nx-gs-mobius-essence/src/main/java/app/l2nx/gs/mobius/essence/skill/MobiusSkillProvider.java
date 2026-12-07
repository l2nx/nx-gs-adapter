package app.l2nx.gs.mobius.essence.skill;

import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill;
import app.l2nx.gs.adapter.api.spi.provider.SkillProvider;
import app.l2nx.gs.mobius.essence.client.ClientDisplay;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.l2jmobius.gameserver.data.xml.SkillData;

public final class MobiusSkillProvider implements SkillProvider {

    private final ClientDisplay display;

    public MobiusSkillProvider(ClientDisplay display) {
        this.display = display;
    }

    @Override
    public String entityName() {
        return "skill";
    }

    @Override
    @SuppressWarnings("unchecked")
    public Collection<Skill> snapshot() {
        final Map<Long, org.l2jmobius.gameserver.mechanics.skill.Skill> byHash =
                (Map<Long, org.l2jmobius.gameserver.mechanics.skill.Skill>)
                        EngineFields.require(SkillData.getInstance(), "_skillsByHash");
        final Map<Integer, List<org.l2jmobius.gameserver.mechanics.skill.Skill>> byId = byHash.values().stream()
                .collect(Collectors.groupingBy(
                        org.l2jmobius.gameserver.mechanics.skill.Skill::getId, TreeMap::new, Collectors.toList()));
        final SkillMapper mapper = new SkillMapper(SkillLearnIndex.build(), new SkillLevelMapper(display));
        return byId.entrySet().stream()
                .map(entry -> mapper.map(entry.getKey(), entry.getValue()))
                .toList();
    }
}
