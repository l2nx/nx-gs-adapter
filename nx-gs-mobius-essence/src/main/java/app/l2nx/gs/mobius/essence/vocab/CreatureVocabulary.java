package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.npc.NpcRace;
import app.l2nx.gs.adapter.api.domain.world.ActorKind;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.actor.enums.creature.InstanceType;
import org.l2jmobius.gameserver.entity.actor.enums.creature.Race;

public final class CreatureVocabulary {

    private CreatureVocabulary() {}

    public static @Nullable CharacterRace characterRace(Race race) {
        return Vocabularies.fromToken(CharacterRace.class, race.name());
    }

    /** Mobius names six client NPC races its own way; the numbered placeholders and the friend marker are no race. */
    public static @Nullable NpcRace npcRace(Race race) {
        return switch (race) {
            case DEMONIC -> NpcRace.DEMON;
            case DIVINE -> NpcRace.ANGEL;
            case ELEMENTAL -> NpcRace.SPIRIT;
            case CONSTRUCT -> NpcRace.NON_LIVING;
            case CASTLE_GUARD -> NpcRace.DEFENDING_ARMY;
            case ETC -> NpcRace.OTHER;
            case FRIEND, UNK_26, UNK_27, UNK_28, UNK_29 -> null;
            default -> Vocabularies.fromToken(NpcRace.class, race.name());
        };
    }

    /** {@code Creature} is the engine's "any" filter and engine subtypes (guards, merchants) have no canonical kind. */
    public static @Nullable ActorKind actorKind(InstanceType type) {
        return switch (type) {
            case Player -> ActorKind.PLAYER;
            case Playable -> ActorKind.PLAYABLE;
            case Summon -> ActorKind.SUMMON;
            case Servitor -> ActorKind.SERVITOR;
            case Pet -> ActorKind.PET;
            case Npc -> ActorKind.NPC;
            case Attackable -> ActorKind.ATTACKABLE;
            case Monster -> ActorKind.MONSTER;
            case RaidBoss -> ActorKind.RAID_BOSS;
            case GrandBoss -> ActorKind.EPIC_BOSS;
            case Chest -> ActorKind.CHEST;
            case Trap -> ActorKind.TRAP;
            case Door -> ActorKind.DOOR;
            default -> null;
        };
    }
}
