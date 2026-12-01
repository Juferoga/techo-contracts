package co.techo.contracts.lease;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.platform.FilteredQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JpaLeaseRepository implements LeaseRepository {

    private final EntityManager entityManager;

    public JpaLeaseRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(Lease lease) {
        entityManager.persist(lease);
    }

    @Override
    public void addGuarantor(Guarantor guarantor) {
        entityManager.persist(guarantor);
    }

    @Override
    public void addRentChange(RentChange change) {
        entityManager.persist(change);
    }

    @Override
    public Optional<Lease> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(Lease.class, id));
    }

    @Override
    public Page<LeaseListing> search(LeaseFilter filter, PageRequest request) {
        return new FilteredQuery(
                "from Lease l join RentalUnit u on u.id = l.unitId join Building b on b.id = u.buildingId")
                .where("l.tenantUserId = :tenant", "tenant", filter.tenantUserId())
                .where("b.ownerUserId = :owner", "owner", filter.ownerUserId())
                .where("l.unitId = :unit", "unit", filter.unitId())
                .where("l.status = :status", "status", filter.status())
                .page(
                        entityManager,
                        LeaseListing.class,
                        "select new co.techo.contracts.lease.LeaseListing(l, u, b)",
                        "l.createdAt, l.id",
                        request);
    }

    @Override
    public List<UUID> findDueToExpire(LocalDate today) {
        return entityManager
                .createQuery(
                        "select l.id from Lease l where l.status = :status and l.endDate < :today order by l.endDate",
                        UUID.class)
                .setParameter("status", LeaseStatus.ACTIVE)
                .setParameter("today", today)
                .getResultList();
    }

    @Override
    public List<Guarantor> guarantorsOf(UUID leaseId) {
        return entityManager
                .createQuery(
                        "select g from Guarantor g where g.leaseId = :lease order by g.fullName, g.id",
                        Guarantor.class)
                .setParameter("lease", leaseId)
                .getResultList();
    }

    @Override
    public List<RentChange> rentChangesOf(UUID leaseId) {
        return entityManager
                .createQuery(
                        "select c from RentChange c where c.leaseId = :lease order by c.effectiveDate",
                        RentChange.class)
                .setParameter("lease", leaseId)
                .getResultList();
    }
}
