package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import java.util.function.Consumer;

public final class CharacterRules {

    private final ReviveRules revive;
    private final ClassChangeRules classChange;
    private final ItemEnchantRules itemEnchant;
    private final ItemAttributeRules itemAttribute;
    private final ItemAugmentationRules itemAugmentation;

    private CharacterRules(Builder b) {
        this.revive = b.revive.build();
        this.classChange = b.classChange.build();
        this.itemEnchant = b.itemEnchant.build();
        this.itemAttribute = b.itemAttribute.build();
        this.itemAugmentation = b.itemAugmentation.build();
    }

    public ReviveRules revive() {
        return revive;
    }

    public ClassChangeRules classChange() {
        return classChange;
    }

    public ItemEnchantRules itemEnchant() {
        return itemEnchant;
    }

    public ItemAttributeRules itemAttribute() {
        return itemAttribute;
    }

    public ItemAugmentationRules itemAugmentation() {
        return itemAugmentation;
    }

    Builder toBuilder() {
        return new Builder(
                revive.toBuilder(),
                classChange.toBuilder(),
                itemEnchant.toBuilder(),
                itemAttribute.toBuilder(),
                itemAugmentation.toBuilder());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterRules)) return false;
        CharacterRules that = (CharacterRules) o;
        return revive.equals(that.revive)
                && classChange.equals(that.classChange)
                && itemEnchant.equals(that.itemEnchant)
                && itemAttribute.equals(that.itemAttribute)
                && itemAugmentation.equals(that.itemAugmentation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(revive, classChange, itemEnchant, itemAttribute, itemAugmentation);
    }

    @Override
    public String toString() {
        return "CharacterRules[revive=" + revive + ", classChange=" + classChange + ", itemEnchant=" + itemEnchant
                + ", itemAttribute=" + itemAttribute + ", itemAugmentation=" + itemAugmentation + "]";
    }

    public static final class Builder {
        private final ReviveRules.Builder revive;
        private final ClassChangeRules.Builder classChange;
        private final ItemEnchantRules.Builder itemEnchant;
        private final ItemAttributeRules.Builder itemAttribute;
        private final ItemAugmentationRules.Builder itemAugmentation;

        Builder() {
            this(
                    new ReviveRules.Builder(),
                    new ClassChangeRules.Builder(),
                    new ItemEnchantRules.Builder(),
                    new ItemAttributeRules.Builder(),
                    new ItemAugmentationRules.Builder());
        }

        private Builder(
                ReviveRules.Builder revive,
                ClassChangeRules.Builder classChange,
                ItemEnchantRules.Builder itemEnchant,
                ItemAttributeRules.Builder itemAttribute,
                ItemAugmentationRules.Builder itemAugmentation) {
            this.revive = revive;
            this.classChange = classChange;
            this.itemEnchant = itemEnchant;
            this.itemAttribute = itemAttribute;
            this.itemAugmentation = itemAugmentation;
        }

        public Builder revive(Consumer<ReviveRules.Builder> change) {
            change.accept(revive);
            return this;
        }

        public Builder classChange(Consumer<ClassChangeRules.Builder> change) {
            change.accept(classChange);
            return this;
        }

        public Builder itemEnchant(Consumer<ItemEnchantRules.Builder> change) {
            change.accept(itemEnchant);
            return this;
        }

        public Builder itemAttribute(Consumer<ItemAttributeRules.Builder> change) {
            change.accept(itemAttribute);
            return this;
        }

        public Builder itemAugmentation(Consumer<ItemAugmentationRules.Builder> change) {
            change.accept(itemAugmentation);
            return this;
        }

        CharacterRules build() {
            return new CharacterRules(this);
        }
    }
}
