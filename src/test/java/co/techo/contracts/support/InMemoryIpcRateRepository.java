package co.techo.contracts.support;

import co.techo.contracts.ipc.IpcRate;
import co.techo.contracts.ipc.IpcRateRepository;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryIpcRateRepository implements IpcRateRepository {

    private final Map<Integer, IpcRate> rows = new TreeMap<>();

    @Override
    public synchronized void add(IpcRate rate) {
        rows.put(rate.year(), rate);
    }

    @Override
    public synchronized Optional<IpcRate> findByYear(int year) {
        return Optional.ofNullable(rows.get(year));
    }

    @Override
    public synchronized List<IpcRate> findAll() {
        return List.copyOf(rows.values());
    }
}
