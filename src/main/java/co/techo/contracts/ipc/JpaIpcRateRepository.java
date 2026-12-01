package co.techo.contracts.ipc;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class JpaIpcRateRepository implements IpcRateRepository {

    private final EntityManager entityManager;

    public JpaIpcRateRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(IpcRate rate) {
        entityManager.persist(rate);
    }

    @Override
    public Optional<IpcRate> findByYear(int year) {
        return Optional.ofNullable(entityManager.find(IpcRate.class, year));
    }

    @Override
    public List<IpcRate> findAll() {
        return entityManager.createQuery("select r from IpcRate r order by r.year", IpcRate.class).getResultList();
    }
}
