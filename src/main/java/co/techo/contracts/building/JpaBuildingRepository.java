package co.techo.contracts.building;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.platform.FilteredQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JpaBuildingRepository implements BuildingRepository {

    private final EntityManager entityManager;

    public JpaBuildingRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(Building building) {
        entityManager.persist(building);
    }

    @Override
    public Optional<Building> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(Building.class, id));
    }

    @Override
    public Page<Building> search(BuildingFilter filter, PageRequest request) {
        return new FilteredQuery("from Building b")
                .where("b.ownerUserId = :owner", "owner", filter.ownerUserId())
                .where("b.campus = :campus", "campus", filter.campus())
                .page(entityManager, Building.class, "select b", "b.createdAt, b.id", request);
    }
}
