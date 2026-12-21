package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.kafka.commands.shop.model.HtmlDialog;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopSnapshot;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Exactly the payload {@code type} names is set. */
public final class OpenShopResult {

    private final Type type;
    private final @Nullable HtmlDialog htmlDialog;
    private final @Nullable ShopSnapshot shop;

    public OpenShopResult(Type type, @Nullable HtmlDialog htmlDialog, @Nullable ShopSnapshot shop) {
        this.type = Objects.requireNonNull(type, "type");
        if ((type == Type.HTML_DIALOG) != (htmlDialog != null) || (type == Type.SHOP) != (shop != null)) {
            throw new IllegalArgumentException("only the payload of the type is set (type=" + type + ", htmlDialog="
                    + htmlDialog + ", shop=" + shop + ")");
        }
        this.htmlDialog = htmlDialog;
        this.shop = shop;
    }

    public Type getType() {
        return type;
    }

    public @Nullable HtmlDialog getHtmlDialog() {
        return htmlDialog;
    }

    public @Nullable ShopSnapshot getShop() {
        return shop;
    }

    public Builder toBuilder() {
        return new Builder().type(type).htmlDialog(htmlDialog).shop(shop);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OpenShopResult)) return false;
        OpenShopResult that = (OpenShopResult) o;
        return type == that.type && Objects.equals(htmlDialog, that.htmlDialog) && Objects.equals(shop, that.shop);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, htmlDialog, shop);
    }

    @Override
    public String toString() {
        return "OpenShopResult[type=" + type + ", htmlDialog=" + htmlDialog + ", shop=" + shop + "]";
    }

    public enum Type {
        HTML_DIALOG,
        SHOP
    }

    public static final class Builder {
        private @Nullable Type type;
        private @Nullable HtmlDialog htmlDialog;
        private @Nullable ShopSnapshot shop;

        public Builder type(@Nullable Type type) {
            this.type = type;
            return this;
        }

        public Builder htmlDialog(@Nullable HtmlDialog htmlDialog) {
            this.htmlDialog = htmlDialog;
            return this;
        }

        public Builder shop(@Nullable ShopSnapshot shop) {
            this.shop = shop;
            return this;
        }

        public OpenShopResult build() {
            return new OpenShopResult(type, htmlDialog, shop);
        }
    }
}
