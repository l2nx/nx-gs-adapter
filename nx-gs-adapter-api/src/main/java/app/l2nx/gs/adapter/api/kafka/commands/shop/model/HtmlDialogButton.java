package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.kafka.commands.shop.ShopArguments;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A button or a link of the dialog. */
public final class HtmlDialogButton {

    private final int click;
    private final @Nullable String label;
    private final @Nullable Type type;

    public HtmlDialogButton(int click, @Nullable String label, @Nullable Type type) {
        if (click < 0) {
            throw new IllegalArgumentException("click must not be negative (got " + click + ")");
        }
        ShopArguments.requireNotBlank(label, "label");
        this.click = click;
        this.label = label;
        this.type = type;
    }

    /** Goes into {@link ShopClick#getClick()} as is. */
    public int getClick() {
        return click;
    }

    /** Goes into {@link ShopClick#getLabel()} as is; {@code null}: only an icon. Untrusted, like the html. */
    public @Nullable String getLabel() {
        return label;
    }

    /** {@code null}: unknown before the click, as for a headless client, which sees only keys of the server. */
    public @Nullable Type getType() {
        return type;
    }

    public Builder toBuilder() {
        return new Builder().click(click).label(label).type(type);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HtmlDialogButton)) return false;
        HtmlDialogButton that = (HtmlDialogButton) o;
        return click == that.click && Objects.equals(label, that.label) && type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(click, label, type);
    }

    @Override
    public String toString() {
        return "HtmlDialogButton[click=" + click + ", label=" + label + ", type=" + type + "]";
    }

    /** What the click opens. */
    public enum Type {
        HTML_DIALOG,
        SHOP,
        /** The host refuses the click with {@link ShopRefusalReason#ACTION_NOT_ALLOWED}. */
        NOT_ALLOWED
    }

    public static final class Builder {
        private int click;
        private @Nullable String label;
        private @Nullable Type type;

        public Builder click(int click) {
            this.click = click;
            return this;
        }

        public Builder label(@Nullable String label) {
            this.label = label;
            return this;
        }

        public Builder type(@Nullable Type type) {
            this.type = type;
            return this;
        }

        public HtmlDialogButton build() {
            return new HtmlDialogButton(click, label, type);
        }
    }
}
