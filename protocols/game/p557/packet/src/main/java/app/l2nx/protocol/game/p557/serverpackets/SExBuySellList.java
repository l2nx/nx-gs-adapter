/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.PacketDecodeException;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Builder;

public sealed interface SExBuySellList extends GameServerPacket {
    int BUY = 0;
    int SELL = 1;

    static SExBuySellList read(ByteBuf body) {
        return Bodies.parse("SExBuySellList", body, in -> {
            final int type = in.readIntLE();
            return switch (type) {
                case BUY -> Buy.read(in);
                case SELL -> Sell.read(in);
                default -> throw new PacketDecodeException("SExBuySellList type " + type + " is unknown");
            };
        });
    }

    /**
     * @param total counts the sold out products too, which {@code products} leaves out
     * @param products the item's count is the stock left, 0 when it is not limited
     */
    @Builder(toBuilder = true)
    record Buy(long adena, int listId, int usedSlots, int total, List<Product> products) implements SExBuySellList {
        public Buy {
            products = List.copyOf(Objects.requireNonNull(products, "products"));
        }

        private static Buy read(ByteBuf in) {
            final long adena = in.readLongLE();
            final int listId = in.readIntLE();
            final int usedSlots = in.readIntLE();
            final int total = in.readUnsignedShortLE();
            final List<Product> products = new ArrayList<>();
            while ((products.size() < total) && in.isReadable()) {
                products.add(Product.read(in));
            }
            return new Buy(adena, listId, usedSlots, total, products);
        }

        @Override
        public void write(ByteBuf out) {
            GameServerExOpcode.EX_BUY_SELL_LIST.write(out);
            out.writeIntLE(BUY);
            out.writeLongLE(adena);
            out.writeIntLE(listId);
            out.writeIntLE(usedSlots);
            out.writeShortLE(total);
            products.forEach(product -> product.write(out));
        }
    }

    /**
     * @param done the answer to a finished purchase or sale, not to an opened shop
     */
    @Builder(toBuilder = true)
    record Sell(int usedSlots, List<Product> items, List<Refund> refunds, boolean done) implements SExBuySellList {
        public Sell {
            items = List.copyOf(Objects.requireNonNull(items, "items"));
            refunds = List.copyOf(Objects.requireNonNull(refunds, "refunds"));
        }

        private static Sell read(ByteBuf in) {
            final int usedSlots = in.readIntLE();
            final int itemCount = Bodies.count(in.readUnsignedShortLE(), in, Product.MIN_BYTES);
            final List<Product> items = new ArrayList<>(itemCount);
            for (int i = 0; i < itemCount; i++) {
                items.add(Product.read(in));
            }
            final int refundCount = Bodies.count(in.readUnsignedShortLE(), in, Refund.MIN_BYTES);
            final List<Refund> refunds = new ArrayList<>(refundCount);
            for (int i = 0; i < refundCount; i++) {
                refunds.add(new Refund(Item.read(in), in.readIntLE(), in.readLongLE()));
            }
            return new Sell(usedSlots, items, refunds, in.readBoolean());
        }

        @Override
        public void write(ByteBuf out) {
            GameServerExOpcode.EX_BUY_SELL_LIST.write(out);
            out.writeIntLE(SELL);
            out.writeIntLE(usedSlots);
            out.writeShortLE(items.size());
            items.forEach(item -> item.write(out));
            out.writeShortLE(refunds.size());
            for (Refund refund : refunds) {
                refund.item().write(out);
                out.writeIntLE(refund.index());
                out.writeLongLE(refund.price());
            }
            out.writeBoolean(done);
        }
    }

    /** @param price of one, in adena; what the shop sells comes with the tax in it */
    record Product(Item item, long price) {
        private static final int MIN_BYTES = Item.MIN_BYTES + Long.BYTES;

        public Product {
            Objects.requireNonNull(item, "item");
        }

        private static Product read(ByteBuf in) {
            return new Product(Item.read(in), in.readLongLE());
        }

        private void write(ByteBuf out) {
            item.write(out);
            out.writeLongLE(price);
        }
    }

    /** @param index the position the client names to take the item back */
    record Refund(Item item, int index, long price) {
        private static final int MIN_BYTES = Item.MIN_BYTES + Integer.BYTES + Long.BYTES;

        public Refund {
            Objects.requireNonNull(item, "item");
        }
    }
}
