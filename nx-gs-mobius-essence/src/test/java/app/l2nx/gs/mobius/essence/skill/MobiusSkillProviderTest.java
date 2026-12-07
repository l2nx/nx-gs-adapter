package app.l2nx.gs.mobius.essence.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectCategory;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.SkillLevel;
import app.l2nx.gs.mobius.essence.client.EssenceClient;
import app.l2nx.gs.mobius.essence.engine.MobiusDatapack;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MobiusSkillProviderTest {

    private static Map<Integer, Skill> skills;

    @BeforeAll
    static void snapshot() {
        MobiusDatapack.load();
        final Collection<Skill> snapshot = new MobiusSkillProvider(EssenceClient.display()).snapshot();
        skills = snapshot.stream().collect(Collectors.toMap(Skill::getId, Function.identity()));
    }

    @Nested
    class Snapshot {

        @Test
        void snapshot_shouldEmitEverySkillWithLevels() {
            assertFalse(skills.isEmpty());
            skills.values().forEach(skill -> {
                assertNotNull(skill.getLevels(), () -> "levels of skill " + skill.getId());
                assertFalse(skill.getLevels().isEmpty(), () -> "levels of skill " + skill.getId());
            });
        }
    }

    @Nested
    class Display {

        @Test
        void snapshot_shouldTakeLevelNameAndDescriptionFromClient() {
            final SkillLevel actual = skills.get(3).getLevels().get(0); // Power Strike level 1

            assertEquals("Power Strike", actual.getName().get("en"));
            assertEquals("""
                    Accumulates power to make a devastating blow.
                    Power 45.
                    No critical.\
                    """, actual.getDescription().get("en"));
        }

        @Test
        void snapshot_shouldTakeClientNameOverDatapackName() {
            assertEquals(
                    "Wind Rider", skills.get(4).getLevels().get(0).getName().get("en")); // datapack: Fast Run
        }
    }

    @Nested
    class EffectCategory {

        @ParameterizedTest(name = "skill {0} -> {1}")
        @CsvSource({
            "52048, BUFF", // Grace Sustention: A2 self buff, isMagic 4
            "115, DEBUFF", // Power Break
            "221, TOGGLE" // Silent Move
        })
        void snapshot_shouldDeriveEffectCategoryFromEngineFlags(int skillId, SkillEffectCategory expected) {
            final Skill actual = skills.get(skillId);

            assertNotNull(actual, () -> "skill " + skillId);
            assertEquals(1, actual.getLevels().get(0).getLevel());
            assertEquals(expected, actual.getEffectCategory());
        }
    }
}
