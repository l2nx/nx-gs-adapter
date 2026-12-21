package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.kafka.commands.shop.ShopArguments;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ShopClick {

    private final int click;
    private final @Nullable String label;
    private final @Nullable Map<String, String> values;

    public ShopClick(int click, @Nullable String label, @Nullable Map<String, String> values) {
        if (click < 0) {
            throw new IllegalArgumentException("click must not be negative (got " + click + ")");
        }
        ShopArguments.requireNotBlank(label, "label");
        this.click = click;
        this.label = label;
        this.values = values == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(values));
    }

    /** Index from 0, in document order, among the dialog's buttons and links with an action: its {@code data-click}. */
    public int getClick() {
        return click;
    }

    /**
     * {@code null}: the button or link shows no text (an icon). A different one on replay, {@code null} against a text
     * included, is {@code WINDOW_CHANGED}.
     */
    public @Nullable String getLabel() {
        return label;
    }

    /** Entered values by input variable name, without the {@code $}; {@code null}: none. */
    public @Nullable Map<String, String> getValues() {
        return values;
    }

    public Builder toBuilder() {
        return new Builder().click(click).label(label).values(values);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopClick)) return false;
        ShopClick that = (ShopClick) o;
        return click == that.click && Objects.equals(label, that.label) && Objects.equals(values, that.values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(click, label, values);
    }

    @Override
    public String toString() {
        return "ShopClick[click=" + click + ", label=" + label + ", values=" + values + "]";
    }

    public static final class Builder {
        private int click;
        private @Nullable String label;
        private @Nullable Map<String, String> values;

        public Builder click(int click) {
            this.click = click;
            return this;
        }

        public Builder label(@Nullable String label) {
            this.label = label;
            return this;
        }

        public Builder values(@Nullable Map<String, String> values) {
            this.values = values;
            return this;
        }

        public ShopClick build() {
            return new ShopClick(click, label, values);
        }
    }
}
