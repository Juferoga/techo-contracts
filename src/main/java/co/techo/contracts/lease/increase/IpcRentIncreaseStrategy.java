package co.techo.contracts.lease.increase;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.math.RoundingMode;

@ApplicationScoped
public class IpcRentIncreaseStrategy implements RentIncreaseStrategy {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public long increasedAmount(long currentAmount, BigDecimal ipcPercentage) {
        long increase = BigDecimal.valueOf(currentAmount)
                .multiply(ipcPercentage)
                .divide(HUNDRED, 0, RoundingMode.DOWN)
                .longValueExact();
        return Math.addExact(currentAmount, increase);
    }
}
