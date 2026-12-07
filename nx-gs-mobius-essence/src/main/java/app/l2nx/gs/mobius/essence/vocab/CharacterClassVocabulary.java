package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassTier;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.actor.enums.player.PlayerClass;

/**
 * Mobius splits one client profession into per-race or per-stage constants ({@code DEATH_BLADE_ELF}, {@code WARG_2});
 * the token is the profession, the tier comes from depth in the engine's parent chain.
 */
public final class CharacterClassVocabulary {

    private static final CharacterClassTier[] TIERS = CharacterClassTier.values();

    private CharacterClassVocabulary() {}

    /** {@code null} when the api has no token for the profession. */
    public static @Nullable CharacterClassRef ref(PlayerClass playerClass) {
        final CharacterClass clazz = clazz(playerClass);
        final int level = playerClass.level();
        return clazz == null || level >= TIERS.length ? null : new CharacterClassRef(clazz, TIERS[level]);
    }

    public static @Nullable CharacterClass clazz(PlayerClass playerClass) {
        final String name = playerClass.name();
        return Vocabularies.fromToken(
                CharacterClass.class,
                switch (playerClass) {
                    case FIGHTER -> "HUMAN_FIGHTER";
                    case MAGE -> "HUMAN_MAGE";
                    case KAMAEL_SOLDIER -> "JIN_KAMAEL_SOLDIER";
                    case SOUL_BREAKER -> "SOULBREAKER";
                    case SOUL_HOUND -> "SOULHOUND";
                    case DEATH_KIGHT_HUMAN, DEATH_KIGHT_ELF, DEATH_KIGHT_DARK_ELF -> "DEATH_KNIGHT";
                    default -> profession(name);
                });
    }

    private static String profession(String name) {
        if (name.startsWith("ASSASSIN_MALE_") || name.startsWith("ASSASSIN_FEMALE_")) {
            return "ESSENCE_ASSASSIN";
        }
        for (String race : new String[] {"_HUMAN", "_DARK_ELF", "_ELF"}) {
            if (name.startsWith("DEATH_") && name.endsWith(race)) {
                return name.substring(0, name.length() - race.length());
            }
        }
        final int stage = name.lastIndexOf('_');
        if (stage > 0 && name.substring(stage + 1).chars().allMatch(Character::isDigit)) {
            return name.substring(0, stage);
        }
        return name;
    }
}
