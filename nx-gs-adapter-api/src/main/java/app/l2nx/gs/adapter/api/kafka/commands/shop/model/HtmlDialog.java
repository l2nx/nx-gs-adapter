package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.ShopArguments;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Untrusted: may hold names and titles of other players, so sanitize it before showing. */
public final class HtmlDialog {

    private final ShopOpenerType opener;
    private final @Nullable Integer npcTemplateId;
    private final String locale;
    private final String html;
    private final List<HtmlDialogButton> buttons;

    public HtmlDialog(
            ShopOpenerType opener,
            @Nullable Integer npcTemplateId,
            String locale,
            String html,
            List<HtmlDialogButton> buttons) {
        ShopArguments.requireOpener(opener, npcTemplateId);
        ShopArguments.requireNotBlank(locale, "locale");
        ShopArguments.requireNotBlank(html, "html");
        this.opener = opener;
        this.npcTemplateId = npcTemplateId;
        this.locale = Objects.requireNonNull(locale, "locale");
        this.html = Objects.requireNonNull(html, "html");
        this.buttons = ShopArguments.freeze(buttons, "buttons");
    }

    public ShopOpenerType getOpener() {
        return opener;
    }

    /** Set exactly for {@link ShopOpenerType#NPC}. */
    public @Nullable Integer getNpcTemplateId() {
        return npcTemplateId;
    }

    /** The language the server served, which may differ from the one the command asked for. */
    public String getLocale() {
        return locale;
    }

    /** Every clickable carries its number in {@code data-click}; no bypass of the server is left. */
    public String getHtml() {
        return html;
    }

    /** Every clickable of the html, in document order. */
    public List<HtmlDialogButton> getButtons() {
        return buttons;
    }

    public Builder toBuilder() {
        return new Builder()
                .opener(opener)
                .npcTemplateId(npcTemplateId)
                .locale(locale)
                .html(html)
                .buttons(buttons);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HtmlDialog)) return false;
        HtmlDialog that = (HtmlDialog) o;
        return opener == that.opener
                && Objects.equals(npcTemplateId, that.npcTemplateId)
                && Objects.equals(locale, that.locale)
                && Objects.equals(html, that.html)
                && Objects.equals(buttons, that.buttons);
    }

    @Override
    public int hashCode() {
        return Objects.hash(opener, npcTemplateId, locale, html, buttons);
    }

    @Override
    public String toString() {
        return "HtmlDialog[opener=" + opener + ", npcTemplateId=" + npcTemplateId + ", locale=" + locale + ", html="
                + html + ", buttons=" + buttons + "]";
    }

    public static final class Builder {
        private @Nullable ShopOpenerType opener;
        private @Nullable Integer npcTemplateId;
        private @Nullable String locale;
        private @Nullable String html;
        private @Nullable List<HtmlDialogButton> buttons;

        public Builder opener(@Nullable ShopOpenerType opener) {
            this.opener = opener;
            return this;
        }

        public Builder npcTemplateId(@Nullable Integer npcTemplateId) {
            this.npcTemplateId = npcTemplateId;
            return this;
        }

        public Builder locale(@Nullable String locale) {
            this.locale = locale;
            return this;
        }

        public Builder html(@Nullable String html) {
            this.html = html;
            return this;
        }

        public Builder buttons(@Nullable List<HtmlDialogButton> buttons) {
            this.buttons = buttons;
            return this;
        }

        public HtmlDialog build() {
            return new HtmlDialog(opener, npcTemplateId, locale, html, buttons);
        }
    }
}
