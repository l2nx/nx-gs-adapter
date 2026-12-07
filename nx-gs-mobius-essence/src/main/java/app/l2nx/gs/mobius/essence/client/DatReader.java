package app.l2nx.gs.mobius.essence.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Little-endian reader over a client DAT file of the {@code Lineage2Ver413} format: 128-byte RSA blocks after a
 * 28-byte header, carrying a zlib stream prefixed with its inflated size. Malformed data fails with an IOException.
 */
final class DatReader {

    private static final String HEADER = "Lineage2Ver413";
    private static final int HEADER_BYTES = 28;
    private static final int TRAILER_BYTES = 20;
    private static final int BLOCK_BYTES = 128;
    private static final int MAX_BLOCK_PAYLOAD = 124;
    private static final String END_MARKER = "SafePackage";

    // The client's own public key: the client only decrypts with it, so it is no secret.
    private static final BigInteger MODULUS = new BigInteger(
            "97df398472ddf737ef0a0cd17e8d172f0fef1661a38a8ae1d6e829bc1c6e4c3cfc19292dda9ef90175e46e7394a18850b6417d03"
                    + "be6eea274d3ed1dde5b5d7bde72cc0a0b71d03608655633881793a02c9a67d9ef2b45eb7c08d4be329083ce450e68f7867b6"
                    + "749314d40511d09bc5744551baa86a89dc38123dc1668fd72d83",
            16);
    private static final BigInteger EXPONENT = BigInteger.valueOf(0x35);

    private final Path file;
    private final ByteBuffer data;

    private DatReader(Path file, byte[] data) {
        this.file = file;
        this.data = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
    }

    static DatReader open(Path file) throws IOException {
        return new DatReader(file, inflate(file, decrypt(file, Files.readAllBytes(file))));
    }

    int uint8() throws IOException {
        require(1);
        return data.get() & 0xff;
    }

    int int16() throws IOException {
        require(2);
        return data.getShort();
    }

    int int32() throws IOException {
        require(4);
        return data.getInt();
    }

    int count() throws IOException {
        final int count = int32();
        if (count < 0) {
            throw fail("negative count " + count);
        }
        return count;
    }

    /** The client's compact int: sign and continuation flags in the first byte, then 7 bits per byte. */
    int compactInt() throws IOException {
        final int first = uint8();
        int value = first & 0x3f;
        if ((first & 0x40) != 0) {
            int shift = 6;
            int next;
            do {
                if (shift > 27) {
                    throw fail("compact int longer than 32 bits");
                }
                next = uint8();
                value |= (next & 0x7f) << shift;
                shift += 7;
            } while ((next & 0x80) != 0);
        }
        return (first & 0x80) != 0 ? -value : value;
    }

    /** A length-prefixed string: positive length = Latin-1 bytes, negative = UTF-16LE chars, both with a NUL. */
    String ascf() throws IOException {
        final int length = compactInt();
        if (length == 0) {
            return "";
        }
        final String text = length > 0
                ? string(length, StandardCharsets.ISO_8859_1)
                : string(Math.multiplyExact(-length, 2), StandardCharsets.UTF_16LE);
        return text.substring(0, text.length() - 1);
    }

    String utf16(int bytes) throws IOException {
        if (bytes < 0 || bytes % 2 != 0) {
            throw fail("bad UTF-16 length " + bytes);
        }
        return string(bytes, StandardCharsets.UTF_16LE);
    }

    void skip(int bytes) throws IOException {
        require(bytes);
        data.position(data.position() + bytes);
    }

    void requireEnd() throws IOException {
        if (!END_MARKER.equals(ascf()) || data.hasRemaining()) {
            throw fail("structure does not end at the end marker");
        }
    }

    IOException fail(String reason) {
        return new IOException(file + " at byte " + data.position() + ": " + reason);
    }

    private String string(int bytes, Charset charset) throws IOException {
        require(bytes);
        final String text = new String(data.array(), data.position(), bytes, charset);
        data.position(data.position() + bytes);
        return text;
    }

    private void require(int bytes) throws IOException {
        if (bytes < 0 || data.remaining() < bytes) {
            throw fail("needs " + bytes + " bytes, " + data.remaining() + " left");
        }
    }

    private static byte[] decrypt(Path file, byte[] raw) throws IOException {
        final int body = raw.length - HEADER_BYTES - TRAILER_BYTES;
        if (body < 0
                || body % BLOCK_BYTES != 0
                || !HEADER.equals(new String(raw, 0, HEADER_BYTES, StandardCharsets.UTF_16LE))) {
            throw new IOException(file + " is not a " + HEADER + " file");
        }
        final ByteArrayOutputStream packed = new ByteArrayOutputStream(body);
        for (int offset = HEADER_BYTES; offset < HEADER_BYTES + body; offset += BLOCK_BYTES) {
            final byte[] block = block(
                    new BigInteger(1, Arrays.copyOfRange(raw, offset, offset + BLOCK_BYTES)).modPow(EXPONENT, MODULUS));
            final int size = block[3] & 0xff;
            if (block[0] != 0 || block[1] != 0 || block[2] != 0 || size > MAX_BLOCK_PAYLOAD) {
                throw new IOException(file + ": block at byte " + offset + " does not decrypt");
            }
            final int padding = -size & 3;
            packed.write(block, BLOCK_BYTES - size - padding, size);
        }
        return packed.toByteArray();
    }

    private static byte[] block(BigInteger value) {
        final byte[] bytes = value.toByteArray();
        final byte[] block = new byte[BLOCK_BYTES];
        final int length = Math.min(bytes.length, BLOCK_BYTES);
        System.arraycopy(bytes, bytes.length - length, block, BLOCK_BYTES - length, length);
        return block;
    }

    private static byte[] inflate(Path file, byte[] packed) throws IOException {
        if (packed.length < 4) {
            throw new IOException(file + ": no inflated size");
        }
        final int size =
                ByteBuffer.wrap(packed, 0, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
        if (size < 0) {
            throw new IOException(file + ": inflated size " + size);
        }
        final byte[] out = new byte[size];
        try (Inflater inflater = new Inflater()) {
            inflater.setInput(packed, 4, packed.length - 4);
            int length = 0;
            while (length < size && !inflater.finished()) {
                final int read = inflater.inflate(out, length, size - length);
                if (read == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                length += read;
            }
            if (length != size || !inflater.finished()) {
                throw new IOException(file + ": inflated " + length + " bytes of a stream declared as " + size);
            }
        } catch (DataFormatException e) {
            throw new IOException(file + ": broken zlib stream", e);
        }
        return out;
    }
}
