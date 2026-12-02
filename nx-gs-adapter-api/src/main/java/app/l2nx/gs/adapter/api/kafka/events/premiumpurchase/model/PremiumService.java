package app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import org.jspecify.annotations.Nullable;

/**
 * Canonical codes for {@link PurchaseService#getCode()}; the wire string is {@link #key()}. Open vocabulary.
 */
public enum PremiumService implements Vocabularies.Keyed {
    NOBLESSE("noblesse"),

    SUBCLASS("subclass"),

    SEX_CHANGE("sex_change"),

    /** {@code params}: {@code old}, {@code new}. */
    NAME_CHANGE("name_change"),

    /** {@code params}: {@code rgb} (hex string, e.g. {@code "0xFFCC00"}). */
    NAME_COLOR_CHANGE("name_color_change"),

    /** {@code params}: {@code rgb}. */
    TITLE_COLOR_CHANGE("title_color_change"),

    /** {@code params}: {@code minutes}, optional {@code skills} ({@code "true"}/{@code "false"}). */
    HERO_TEMPORARY("hero_temporary"),

    CLAN_LVL_UP("clan_lvl_up"),

    /** {@code params}: {@code skill_id}, {@code level}. */
    CLAN_SKILL_BUY("clan_skill_buy"),

    /** {@code params}: {@code count}. */
    CLAN_REP_BUY("clan_rep_buy"),

    /** {@code params}: {@code count}. */
    CLAN_FAME_BUY("clan_fame_buy"),

    CLAN_CREATE_PENALTY_REMOVE("clan_create_penalty_remove"),

    CLAN_JOIN_PENALTY_REMOVE("clan_join_penalty_remove"),

    CLAN_INVITE_PENALTY_REMOVE("clan_invite_penalty_remove"),

    ALLY_PENALTY_REMOVE("ally_penalty_remove"),

    /** {@code params}: {@code count}. */
    LEVEL_UP("level_up"),

    /** {@code params}: {@code count}. */
    LEVEL_DOWN("level_down"),

    /** Clears negative reputation (karma on HighFive). */
    REPUTATION_RECOVER("reputation_recover"),

    PK_RECOVER("pk_recover"),

    VITALITY_RECOVER("vitality_recover"),

    /** {@code params}: {@code item_obj_id}, optional {@code grade} ({@code "white"}/{@code "blue"}/{@code "purple"}). */
    AUGMENTATION("augmentation"),

    /** {@code params}: {@code count}. */
    OLYMPIAD_PTS_BUY("olympiad_pts_buy"),

    /** {@code params}: {@code from_char_id}, {@code to_char_id}. */
    SOUL_CLOAK_TRANSFER("soul_cloak_transfer"),

    PREMIUM_ACCOUNT_1H("premium_account_1h"),

    PREMIUM_ACCOUNT_4H("premium_account_4h"),

    PREMIUM_ACCOUNT_1D("premium_account_1d"),

    PREMIUM_ACCOUNT_7D("premium_account_7d"),

    PREMIUM_ACCOUNT_30D("premium_account_30d");

    private final String key;

    PremiumService(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }

    public static @Nullable PremiumService fromToken(@Nullable String token) {
        return Vocabularies.fromToken(PremiumService.class, token);
    }
}
