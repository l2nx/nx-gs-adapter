package app.l2nx.gs.adapter.api.domain.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.WireGson;
import java.time.Instant;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MailRefTest {

    private static final Instant EXPIRES_AT = Instant.parse("2027-01-03T10:15:30Z");

    @Nested
    class Constructor {

        @ParameterizedTest(name = "mailId={0}")
        @ValueSource(longs = {0, -1})
        void constructor_shouldReject_whenMailIdNotPositive(long mailId) {
            assertThrows(IllegalArgumentException.class, () -> new MailRef(mailId, EXPIRES_AT));
        }

        @Test
        void constructor_shouldReject_whenExpiresAtNull() {
            assertThrows(NullPointerException.class, () -> new MailRef(42L, null));
        }
    }

    @Nested
    class Equality {

        // 2038-01-19T03:14:07Z is the last second a packet can carry
        @ParameterizedTest(name = "{0} and {1}: {2}")
        @CsvSource({
            "2027-01-03T10:15:30Z,     2027-01-03T10:15:30Z, true",
            "2027-01-03T10:15:30.999Z, 2027-01-03T10:15:30Z, true",
            "2027-01-03T10:15:31Z,     2027-01-03T10:15:30Z, false",
            "2040-05-01T00:00:00Z,     2038-01-19T03:14:07Z, true",
            "2040-05-01T00:00:00Z,     2041-05-01T00:00:00Z, true",
            "2040-05-01T00:00:00Z,     2038-01-19T03:14:06Z, false"
        })
        void equals_shouldCompareCappedUnixSeconds(Instant one, Instant other, boolean expected) {
            MailRef first = new MailRef(42L, one);
            MailRef second = new MailRef(42L, other);

            assertEquals(expected, first.equals(second));
            assertEquals(expected, second.equals(first));
            assertEquals(expected, first.hashCode() == second.hashCode());
        }

        @Test
        void equals_shouldTellMailsWithOneExpiryApart() {
            assertNotEquals(new MailRef(42L, EXPIRES_AT), new MailRef(43L, EXPIRES_AT));
        }
    }

    @Test
    void gson_shouldRoundtripWithTheFullExpiry() {
        Instant afterTheCap = Instant.parse("2040-05-01T00:00:00Z");

        String json = WireGson.GSON.toJson(new MailRef(42L, afterTheCap));

        assertEquals("{\"mailId\":42,\"expiresAt\":\"2040-05-01T00:00:00Z\"}", json);
        assertEquals(afterTheCap, WireGson.GSON.fromJson(json, MailRef.class).getExpiresAt());
    }
}
