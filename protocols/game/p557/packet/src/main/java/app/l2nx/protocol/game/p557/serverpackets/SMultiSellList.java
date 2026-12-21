/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import lombok.Builder;

/**
 * One page of a multisell list: the list is complete with the page that is {@code finished}.
 *
 * @param type 0 for the usual window
 * @param page from 1
 */
@Builder(toBuilder = true)
public record SMultiSellList(
        int listId, int type, int page, boolean finished, int pageSize, boolean withChances, List<Entry> entries)
        implements GameServerPacket {
    private static final int ALWAYS_32 = 32;

    public SMultiSellList {
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }

    public static SMultiSellList read(ByteBuf body) {
        return Bodies.parse("SMultiSellList", body, in -> {
            in.skipBytes(1);
            final SMultiSellListBuilder list = builder()
                    .listId(in.readIntLE())
                    .type(in.readUnsignedByte())
                    .page(in.readIntLE())
                    .finished(in.readIntLE() != 0)
                    .pageSize(in.readIntLE());
            final int count = in.readIntLE();
            in.skipBytes(1);
            list.withChances(in.readBoolean());
            in.skipBytes(Integer.BYTES);
            return list.entries(list(in, Bodies.count(count, in, Entry.MIN_BYTES), Entry::read))
                    .build();
        });
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.MULTI_SELL_LIST.opcode());
        out.writeByte(0);
        out.writeIntLE(listId);
        out.writeByte(type);
        out.writeIntLE(page);
        out.writeIntLE(finished ? 1 : 0);
        out.writeIntLE(pageSize);
        out.writeIntLE(entries.size());
        out.writeByte(0);
        out.writeBoolean(withChances);
        out.writeIntLE(ALWAYS_32);
        entries.forEach(entry -> entry.write(out));
    }

    private static <T> List<T> list(ByteBuf in, int count, Function<ByteBuf, T> reader) {
        final List<T> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(reader.apply(in));
        }
        return list;
    }

    /**
     * @param enchantLevel of the character's item the entry takes, with its {@code details}; the client sends them back
     */
    @Builder(toBuilder = true)
    public record Entry(
            int entryId,
            boolean stackable,
            int enchantLevel,
            Details details,
            List<Product> products,
            List<Ingredient> ingredients) {
        private static final int MIN_BYTES =
                Integer.BYTES + Byte.BYTES + Short.BYTES + Details.MIN_BYTES + (2 * Short.BYTES);

        public Entry {
            Objects.requireNonNull(details, "details");
            products = List.copyOf(Objects.requireNonNull(products, "products"));
            ingredients = List.copyOf(Objects.requireNonNull(ingredients, "ingredients"));
        }

        private static Entry read(ByteBuf in) {
            final int entryId = in.readIntLE();
            final boolean stackable = in.readBoolean();
            final int enchantLevel = in.readUnsignedShortLE();
            final Details details = Details.read(in);
            final int products = in.readUnsignedShortLE();
            final int ingredients = in.readUnsignedShortLE();
            return new Entry(
                    entryId,
                    stackable,
                    enchantLevel,
                    details,
                    list(in, Bodies.count(products, in, Product.MIN_BYTES), Product::read),
                    list(in, Bodies.count(ingredients, in, Ingredient.MIN_BYTES), Ingredient::read));
        }

        private void write(ByteBuf out) {
            out.writeIntLE(entryId);
            out.writeBoolean(stackable);
            out.writeShortLE(enchantLevel);
            details.write(out);
            out.writeShortLE(products.size());
            out.writeShortLE(ingredients.size());
            products.forEach(product -> product.write(out));
            ingredients.forEach(ingredient -> ingredient.write(out));
        }
    }

    /**
     * @param itemId a negative id stands for points, such as -200 for clan reputation
     * @param type2 the client's item group as in {@link Item}, 0xFFFF for points
     * @param chanceMicroPercent percent times 1 000 000; meaningless unless the list is {@code withChances}
     */
    @Builder(toBuilder = true)
    public record Product(
            int itemId,
            long bodyPart,
            int type2,
            long count,
            int enchantLevel,
            int chanceMicroPercent,
            Details details) {
        private static final int MIN_BYTES =
                (2 * Integer.BYTES) + (2 * Long.BYTES) + (2 * Short.BYTES) + Details.MIN_BYTES;

        public Product {
            Objects.requireNonNull(details, "details");
        }

        private static Product read(ByteBuf in) {
            return builder()
                    .itemId(in.readIntLE())
                    .bodyPart(in.readLongLE())
                    .type2(in.readUnsignedShortLE())
                    .count(in.readLongLE())
                    .enchantLevel(in.readUnsignedShortLE())
                    .chanceMicroPercent(in.readIntLE())
                    .details(Details.read(in))
                    .build();
        }

        private void write(ByteBuf out) {
            out.writeIntLE(itemId);
            out.writeLongLE(bodyPart);
            out.writeShortLE(type2);
            out.writeLongLE(count);
            out.writeShortLE(enchantLevel);
            out.writeIntLE(chanceMicroPercent);
            details.write(out);
        }
    }

    /** Points are encoded in {@code itemId} and {@code type2} as in {@link Product}. */
    @Builder(toBuilder = true)
    public record Ingredient(int itemId, int type2, long count, int enchantLevel, Details details) {
        private static final int MIN_BYTES = Integer.BYTES + Long.BYTES + (2 * Short.BYTES) + Details.MIN_BYTES;

        public Ingredient {
            Objects.requireNonNull(details, "details");
        }

        private static Ingredient read(ByteBuf in) {
            return new Ingredient(
                    in.readIntLE(),
                    in.readUnsignedShortLE(),
                    in.readLongLE(),
                    in.readUnsignedShortLE(),
                    Details.read(in));
        }

        private void write(ByteBuf out) {
            out.writeIntLE(itemId);
            out.writeShortLE(type2);
            out.writeLongLE(count);
            out.writeShortLE(enchantLevel);
            details.write(out);
        }
    }

    /** An item without these still carries every part on the wire, as zeros. */
    public record Details(Item.Augmentation augmentation, Item.Attribute attribute, Item.Ensoul ensoul) {
        private static final int MIN_BYTES = (3 * Integer.BYTES) + (8 * Short.BYTES) + (3 * Byte.BYTES);

        public Details {
            Objects.requireNonNull(augmentation, "augmentation");
            Objects.requireNonNull(attribute, "attribute");
            Objects.requireNonNull(ensoul, "ensoul");
        }

        private static Details read(ByteBuf in) {
            final Details details = new Details(
                    new Item.Augmentation(in.readIntLE(), in.readIntLE(), in.readIntLE()),
                    Item.Attribute.read(in),
                    new Item.Ensoul(options(in), options(in)));
            in.skipBytes(1);
            return details;
        }

        private static List<Integer> options(ByteBuf in) {
            return list(in, Bodies.count(in.readUnsignedByte(), in, Integer.BYTES), ByteBuf::readIntLE);
        }

        private void write(ByteBuf out) {
            out.writeIntLE(augmentation.option1Id());
            out.writeIntLE(augmentation.option2Id());
            out.writeIntLE(augmentation.option3Id());
            attribute.write(out);
            writeOptions(out, ensoul.regular());
            writeOptions(out, ensoul.special());
            out.writeByte(0);
        }

        private static void writeOptions(ByteBuf out, List<Integer> options) {
            out.writeByte(options.size());
            options.forEach(out::writeIntLE);
        }
    }
}
