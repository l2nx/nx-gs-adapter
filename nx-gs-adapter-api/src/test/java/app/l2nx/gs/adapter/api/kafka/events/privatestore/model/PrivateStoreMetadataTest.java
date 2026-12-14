package app.l2nx.gs.adapter.api.kafka.events.privatestore.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PrivateStoreMetadataTest {

    private static Map<String, String> metadata(PrivateStoreMetadataKey key, String value) {
        return Collections.singletonMap(key.key(), value);
    }

    @Test
    void accessors_shouldReturnNull_whenMetadataNullOrEmpty() {
        Map<String, String> empty = new HashMap<String, String>();

        assertNull(PrivateStoreMetadata.sellerAppFee(null));
        assertNull(PrivateStoreMetadata.sellerAppFee(empty));
        assertNull(PrivateStoreMetadata.sellerAppFeePercent(null));
        assertNull(PrivateStoreMetadata.sellerAppFeePercent(empty));
        assertNull(PrivateStoreMetadata.buyerAppFee(null));
        assertNull(PrivateStoreMetadata.buyerAppFee(empty));
        assertNull(PrivateStoreMetadata.buyerAppFeePercent(null));
        assertNull(PrivateStoreMetadata.buyerAppFeePercent(empty));
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"0", "-3", "abc", "1.5", "99999999999999999999"})
    void appFees_shouldReturnNull_whenAdenaZeroOrInvalid(String adena) {
        assertNull(PrivateStoreMetadata.sellerAppFee(metadata(PrivateStoreMetadataKey.SELLER_APP_FEE_ADENA, adena)));
        assertNull(PrivateStoreMetadata.buyerAppFee(metadata(PrivateStoreMetadataKey.BUYER_APP_FEE_ADENA, adena)));
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"-1", "x", "5.0", "99999999999"})
    void appFeePercents_shouldReturnNull_whenInvalid(String percent) {
        assertNull(PrivateStoreMetadata.sellerAppFeePercent(
                metadata(PrivateStoreMetadataKey.SELLER_APP_FEE_PERCENT, percent)));
        assertNull(PrivateStoreMetadata.buyerAppFeePercent(
                metadata(PrivateStoreMetadataKey.BUYER_APP_FEE_PERCENT, percent)));
    }

    @Nested
    class SellerAccessors {

        @Test
        void sellerAppFee_shouldReadAnAdenaFee() {
            Fee actual =
                    PrivateStoreMetadata.sellerAppFee(metadata(PrivateStoreMetadataKey.SELLER_APP_FEE_ADENA, " 1500 "));

            assertEquals(Fee.of(57, 1500L), actual);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 75, 100})
        void sellerAppFeePercent_shouldAcceptPercentUpToHundred(int percent) {
            assertEquals(
                    Integer.valueOf(percent),
                    PrivateStoreMetadata.sellerAppFeePercent(
                            metadata(PrivateStoreMetadataKey.SELLER_APP_FEE_PERCENT, String.valueOf(percent))));
        }

        @Test
        void sellerAppFeePercent_shouldReturnNull_whenAboveHundred() {
            assertNull(PrivateStoreMetadata.sellerAppFeePercent(
                    metadata(PrivateStoreMetadataKey.SELLER_APP_FEE_PERCENT, "101")));
        }

        @Test
        void sellerAccessors_shouldIgnoreBuyerEntries() {
            Map<String, String> buyerOnly = new HashMap<String, String>();
            buyerOnly.put(PrivateStoreMetadataKey.BUYER_APP_FEE_ADENA.key(), "100");
            buyerOnly.put(PrivateStoreMetadataKey.BUYER_APP_FEE_PERCENT.key(), "5");

            assertNull(PrivateStoreMetadata.sellerAppFee(buyerOnly));
            assertNull(PrivateStoreMetadata.sellerAppFeePercent(buyerOnly));
        }
    }

    @Nested
    class BuyerAccessors {

        @Test
        void buyerAppFee_shouldReadAnAdenaFee() {
            Fee actual =
                    PrivateStoreMetadata.buyerAppFee(metadata(PrivateStoreMetadataKey.BUYER_APP_FEE_ADENA, "1500"));

            assertEquals(Fee.of(57, 1500L), actual);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 75, 150})
        void buyerAppFeePercent_shouldAcceptPercentAboveHundred(int percent) {
            assertEquals(
                    Integer.valueOf(percent),
                    PrivateStoreMetadata.buyerAppFeePercent(
                            metadata(PrivateStoreMetadataKey.BUYER_APP_FEE_PERCENT, String.valueOf(percent))));
        }

        @Test
        void buyerAccessors_shouldIgnoreSellerEntries() {
            Map<String, String> sellerOnly = new HashMap<String, String>();
            sellerOnly.put(PrivateStoreMetadataKey.SELLER_APP_FEE_ADENA.key(), "100");
            sellerOnly.put(PrivateStoreMetadataKey.SELLER_APP_FEE_PERCENT.key(), "5");

            assertNull(PrivateStoreMetadata.buyerAppFee(sellerOnly));
            assertNull(PrivateStoreMetadata.buyerAppFeePercent(sellerOnly));
        }
    }
}
