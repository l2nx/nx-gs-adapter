package app.l2nx.gs.mobius.essence.skill.effect;

import app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectScope;
import app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.StatModifier;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.effect.SkillEffect;
import app.l2nx.gs.mobius.essence.engine.HandlerParams;
import app.l2nx.gs.mobius.essence.vocab.EffectVocabulary;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.config.PlayerConfig;
import org.l2jmobius.gameserver.mechanics.effects.AbstractEffect;
import org.l2jmobius.gameserver.mechanics.skill.EffectScope;
import org.l2jmobius.gameserver.mechanics.skill.Skill;

/** The effects of one Mobius skill level, every scope in engine order. */
public final class SkillEffectMapper {

    private SkillEffectMapper() {}

    public static @Nullable List<SkillEffect> effects(Skill skill) {
        final List<SkillEffect> out = new ArrayList<>();
        for (EffectScope scope : EffectScope.values()) {
            final List<AbstractEffect> effects = skill.getEffects(scope);
            if (effects == null) {
                continue;
            }
            final SkillEffectScope canonicalScope = skill.isPassive() ? SkillEffectScope.PASSIVE : scope(scope);
            for (AbstractEffect effect : effects) {
                out.addAll(map(effect, canonicalScope, scope.name()));
            }
        }
        return out.isEmpty() ? null : out;
    }

    private static List<SkillEffect> map(AbstractEffect effect, SkillEffectScope scope, String scopeRaw) {
        final HandlerParams.Captured captured = HandlerParams.of(effect);
        final String handler =
                captured != null ? captured.name() : effect.getClass().getSimpleName();
        final Map<String, String> raw = captured != null && captured.params() != null ? captured.params() : Map.of();
        final List<StatModifier> modifiers = EffectStatModifiers.of(effect, handler, raw);
        final Integer tickIntervalMs =
                effect.getTicks() > 0 ? Math.toIntExact(effect.getTicks() * PlayerConfig.EFFECT_TICK_RATIO) : null;
        final List<EffectVocabulary.Spec> specs = EffectVocabulary.specs(handler);
        if (specs.isEmpty()) {
            final SkillEffectType type = modifiers != null ? SkillEffectType.STAT_MODIFIER : null;
            return List.of(effect(handler, type, scope, scopeRaw, null, raw, null, tickIntervalMs, modifiers));
        }
        final List<SkillEffect> out = new ArrayList<>();
        for (EffectVocabulary.Spec spec : specs) {
            final SkillEffectType type = spec.type().apply(raw);
            final Map<String, String> params = new LinkedHashMap<>();
            if (type != null) {
                spec.params().accept(raw, params);
            }
            out.add(effect(
                    handler,
                    type,
                    scope,
                    scopeRaw,
                    params.isEmpty() ? null : params,
                    raw,
                    type == null ? null : spec.value().apply(raw),
                    tickIntervalMs,
                    out.isEmpty() ? modifiers : null));
        }
        return out;
    }

    private static SkillEffect effect(
            String handler,
            @Nullable SkillEffectType type,
            SkillEffectScope scope,
            String scopeRaw,
            @Nullable Map<String, String> params,
            Map<String, String> raw,
            @Nullable Double value,
            @Nullable Integer tickIntervalMs,
            @Nullable List<StatModifier> modifiers) {
        return SkillEffect.builder()
                .type(type)
                .typeRaw(handler)
                .scope(scope)
                .scopeRaw(scopeRaw)
                .params(params)
                .paramsRaw(raw.isEmpty() ? null : raw)
                .value(value)
                .tickIntervalMs(tickIntervalMs)
                .statModifiers(modifiers)
                .build();
    }

    private static SkillEffectScope scope(EffectScope scope) {
        return switch (scope) {
            case GENERAL -> SkillEffectScope.TARGET;
            case START -> SkillEffectScope.CAST_START;
            case SELF -> SkillEffectScope.SELF;
            case CHANNELING -> SkillEffectScope.CHANNELING;
            case PVP -> SkillEffectScope.PVP;
            case PVE -> SkillEffectScope.PVE;
            case END -> SkillEffectScope.ABNORMAL_END;
        };
    }
}
