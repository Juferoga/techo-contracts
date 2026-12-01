package co.techo.contracts.ipc;

import co.techo.contracts.platform.UnitOfWork;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.util.List;

@ApplicationScoped
public class IpcRateService {

    private final UnitOfWork unitOfWork;
    private final IpcRateRepository rates;

    public IpcRateService(UnitOfWork unitOfWork, IpcRateRepository rates) {
        this.unitOfWork = unitOfWork;
        this.rates = rates;
    }

    public List<IpcRate> list() {
        return unitOfWork.execute(rates::findAll);
    }

    public IpcRate save(int year, BigDecimal percentage) {
        return unitOfWork.execute(() -> rates.findByYear(year)
                .map(existing -> {
                    existing.changePercentage(percentage);
                    return existing;
                })
                .orElseGet(() -> {
                    IpcRate created = new IpcRate(year, percentage);
                    rates.add(created);
                    return created;
                }));
    }
}
