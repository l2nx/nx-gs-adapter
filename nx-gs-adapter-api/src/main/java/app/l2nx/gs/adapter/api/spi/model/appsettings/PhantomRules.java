package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** How a character the app placed in the world looks to other players. */
public final class PhantomRules {

    public static final int TITLE_MAX_CODE_POINTS = 16;
    /** The platform's name over a placed character; a server file sets its own or an empty value for none. */
    public static final String DEFAULT_TITLE_TEXT = "l2nx.app";

    public static final AppRules.Range TITLE_COLOR_RGB = AppRules.Range.between(0, 0xFFFFFF);

    private final @Nullable String titleText;
    private final int titleColorRgb;

    private PhantomRules(Builder b) {
        String title = b.titleText;
        if (title != null
                && (title.trim().isEmpty() || title.codePointCount(0, title.length()) > TITLE_MAX_CODE_POINTS)) {
            throw new IllegalArgumentException("AppRules.appSession.phantom.titleText must be null or 1-"
                    + TITLE_MAX_CODE_POINTS + " code points, not blank: '" + title + "'");
        }
        TITLE_COLOR_RGB.check("appSession.phantom.titleColorRgb", b.titleColorRgb);
        this.titleText = title;
        this.titleColorRgb = b.titleColorRgb;
    }

    /** Display-only title over a placed character; {@code null}: no override, the character shows its own title. */
    public @Nullable String titleText() {
        return titleText;
    }

    /** RGB of {@link #titleText()}, {@code 0xRRGGBB}; used only when the text is set. */
    public int titleColorRgb() {
        return titleColorRgb;
    }

    Builder toBuilder() {
        return new Builder().titleText(titleText).titleColorRgb(titleColorRgb);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PhantomRules)) return false;
        PhantomRules that = (PhantomRules) o;
        return titleColorRgb == that.titleColorRgb && Objects.equals(titleText, that.titleText);
    }

    @Override
    public int hashCode() {
        return Objects.hash(titleText, titleColorRgb);
    }

    @Override
    public String toString() {
        return "PhantomRules[titleText=" + titleText + ", titleColorRgb=" + String.format("%06X", titleColorRgb) + "]";
    }

    public static final class Builder {
        private @Nullable String titleText = DEFAULT_TITLE_TEXT;
        private int titleColorRgb = 0xFFFF00;

        Builder() {}

        public Builder titleText(@Nullable String titleText) {
            this.titleText = titleText;
            return this;
        }

        public Builder titleColorRgb(int titleColorRgb) {
            this.titleColorRgb = titleColorRgb;
            return this;
        }

        PhantomRules build() {
            return new PhantomRules(this);
        }
    }
}
