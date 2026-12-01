package co.techo.contracts.lease.increase;

import java.math.BigDecimal;

public interface RentIncreaseStrategy {

    long increasedAmount(long currentAmount, BigDecimal ipcPercentage);
}
