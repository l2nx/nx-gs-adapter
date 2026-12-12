package app.l2nx.gs.adapter.api.kafka.sync.gd.attribute;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.item.AttributeStoneType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AttributeStoneTest {

    private static AttributeStone.Builder stone() {
        return AttributeStone.builder()
                .itemTemplateId(9_546)
                .attribute(Attribute.FIRE)
                .type(AttributeStoneType.STONE);
    }

    static Stream<Arguments> invalidStones() {
        return Stream.of(
                Arguments.of("itemTemplateId 0", stone().itemTemplateId(0)),
                Arguments.of("no attribute", stone().attribute(null)),
                Arguments.of("no type", stone().type(null)));
    }

    @Nested
    class Validate {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.attribute.AttributeStoneTest#invalidStones")
        void build_shouldReject_whenStoneBreaksTheContract(String reason, AttributeStone.Builder builder) {
            assertThrows(IllegalArgumentException.class, builder::build);
        }
    }

    @Nested
    class Json {

        @Test
        void toJson_shouldCarryTheContractFieldNames() {
            JsonObject actual = new Gson().toJsonTree(stone().build()).getAsJsonObject();

            assertEquals(9_546, actual.get("itemTemplateId").getAsInt());
            assertEquals("FIRE", actual.get("attribute").getAsString());
            assertEquals("STONE", actual.get("type").getAsString());
            assertFalse(actual.has("etcItemType"), "etcItemType is derived, not a wire field");
        }

        @Test
        void toBuilderAndJackson_shouldRoundTripEveryField() throws IOException {
            ObjectMapper mapper = new ObjectMapper().registerModule(new ParameterNamesModule());
            AttributeStone expected = stone().build();

            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, mapper.readValue(mapper.writeValueAsString(expected), AttributeStone.class));
        }
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(AttributeStone.class).verify();
    }
}
