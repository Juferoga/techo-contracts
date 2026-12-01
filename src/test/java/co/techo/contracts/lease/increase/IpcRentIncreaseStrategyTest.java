package co.techo.contracts.lease.increase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IpcRentIncreaseStrategyTest {

    private final RentIncreaseStrategy strategy = new IpcRentIncreaseStrategy();

    @ParameterizedTest
    @CsvSource({
        "1000000, 5.20, 1052000",
        "999999, 5.20, 1051998",
        "850000, 0.00, 850000",
        "1, 99.99, 1"
    })
    void addsThePercentageAndDropsFractionsOfAPeso(long current, BigDecimal percentage, long expected) {
        assertEquals(expected, strategy.increasedAmount(current, percentage));
    }
}
