package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.item.ArmorType;
import app.l2nx.gs.adapter.api.domain.item.WeaponType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

public final class ItemTypeVocabulary {

    private ItemTypeVocabulary() {}

    public static @Nullable WeaponType weaponType(String token) {
        return switch (token.trim()) {
            case "DUALFIST" -> WeaponType.DUAL_FIST;
            case "DUAL" -> WeaponType.DUAL_SWORD;
            case "FISHINGROD" -> WeaponType.FISHING_ROD;
            case "ANCIENTSWORD" -> WeaponType.ANCIENT_SWORD;
            case "DUALDAGGER" -> WeaponType.DUAL_DAGGER;
            case "OWNTHING" -> WeaponType.OWN_THING;
            case "TWOHANDCROSSBOW" -> WeaponType.TWO_HAND_CROSSBOW;
            case "DUALBLUNT" -> WeaponType.DUAL_BLUNT;
            default -> Vocabularies.fromToken(WeaponType.class, token.trim());
        };
    }

    public static @Nullable ArmorType armorType(String token) {
        return Vocabularies.fromToken(ArmorType.class, token.trim());
    }

    /** All tokens canonical, else {@code null}: a partial list would widen or narrow the engine's filter. */
    public static @Nullable List<String> weaponTypes(List<String> tokens) {
        return allCanonical(tokens, ItemTypeVocabulary::weaponType);
    }

    public static @Nullable List<String> armorTypes(List<String> tokens) {
        return allCanonical(tokens, ItemTypeVocabulary::armorType);
    }

    private static <E extends Enum<E>> @Nullable List<String> allCanonical(
            List<String> tokens, Function<String, @Nullable E> lookup) {
        final List<String> out = new ArrayList<>();
        for (String token : tokens) {
            final E type = lookup.apply(token);
            if (type == null) {
                return null;
            }
            out.add(type.name());
        }
        return out.isEmpty() ? null : out;
    }
}
