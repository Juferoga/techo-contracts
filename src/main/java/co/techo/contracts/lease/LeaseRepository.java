package co.techo.contracts.lease;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaseRepository {

    void add(Lease lease);

    void addGuarantor(Guarantor guarantor);

    void addRentChange(RentChange change);

    Optional<Lease> findById(UUID id);

    Page<LeaseListing> search(LeaseFilter filter, PageRequest request);

    List<UUID> findDueToExpire(LocalDate today);

    List<Guarantor> guarantorsOf(UUID leaseId);

    List<RentChange> rentChangesOf(UUID leaseId);
}
