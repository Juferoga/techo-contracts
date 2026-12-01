package co.techo.contracts.unit.photo;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JpaUnitPhotoRepository implements UnitPhotoRepository {

    private final EntityManager entityManager;

    public JpaUnitPhotoRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(UnitPhoto photo) {
        entityManager.persist(photo);
    }

    @Override
    public void remove(UnitPhoto photo) {
        entityManager.remove(photo);
    }

    @Override
    public Optional<UnitPhoto> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(UnitPhoto.class, id));
    }

    @Override
    public List<UnitPhoto> findByUnit(UUID unitId) {
        return entityManager
                .createQuery(
                        "select p from UnitPhoto p where p.unitId = :unit order by p.createdAt, p.id", UnitPhoto.class)
                .setParameter("unit", unitId)
                .getResultList();
    }

    @Override
    public boolean existsByObjectKey(String objectKey) {
        return entityManager
                .createQuery("select count(*) from UnitPhoto p where p.objectKey = :key", Long.class)
                .setParameter("key", objectKey)
                .getSingleResult() > 0;
    }
}
