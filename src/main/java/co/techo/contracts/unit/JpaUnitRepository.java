package co.techo.contracts.unit;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.platform.FilteredQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JpaUnitRepository implements UnitRepository {

    private final EntityManager entityManager;

    public JpaUnitRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(RentalUnit unit) {
        entityManager.persist(unit);
    }

    @Override
    public Optional<RentalUnit> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(RentalUnit.class, id));
    }

    @Override
    public boolean existsByCode(UUID buildingId, String code) {
        return entityManager
                .createQuery(
                        "select count(*) from RentalUnit u where u.buildingId = :building and u.code = :code",
                        Long.class)
                .setParameter("building", buildingId)
                .setParameter("code", code)
                .getSingleResult() > 0;
    }

    @Override
    public Page<UnitListing> search(UnitFilter filter, PageRequest request) {
        return new FilteredQuery("from RentalUnit u join Building b on b.id = u.buildingId")
                .where("u.buildingId = :building", "building", filter.buildingId())
                .where("b.ownerUserId = :owner", "owner", filter.ownerUserId())
                .where("u.status = :status", "status", filter.status())
                .where("u.type = :type", "type", filter.type())
                .where("b.campus = :campus", "campus", filter.campus())
                .page(
                        entityManager,
                        UnitListing.class,
                        "select new co.techo.contracts.unit.UnitListing(u, b)",
                        "b.name, u.code, u.id",
                        request);
    }
}
