package co.techo.contracts.ipc;

import java.util.List;
import java.util.Optional;

public interface IpcRateRepository {

    void add(IpcRate rate);

    Optional<IpcRate> findByYear(int year);

    List<IpcRate> findAll();
}
