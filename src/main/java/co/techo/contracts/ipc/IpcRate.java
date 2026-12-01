package co.techo.contracts.ipc;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "ipc_rates")
public class IpcRate {

    @Id
    @Column(name = "year")
    private int year;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal percentage;

    protected IpcRate() {
    }

    public IpcRate(int year, BigDecimal percentage) {
        this.year = year;
        this.percentage = percentage;
    }

    public int year() {
        return year;
    }

    public BigDecimal percentage() {
        return percentage;
    }

    public void changePercentage(BigDecimal newPercentage) {
        percentage = newPercentage;
    }
}
