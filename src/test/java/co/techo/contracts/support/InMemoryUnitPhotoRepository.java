package co.techo.contracts.support;

import co.techo.contracts.unit.photo.UnitPhoto;
import co.techo.contracts.unit.photo.UnitPhotoRepository;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryUnitPhotoRepository implements UnitPhotoRepository {

    private final Map<UUID, UnitPhoto> rows = new LinkedHashMap<>();

    @Override
    public synchronized void add(UnitPhoto photo) {
        rows.put(photo.id(), photo);
    }

    @Override
    public synchronized void remove(UnitPhoto photo) {
        rows.remove(photo.id());
    }

    @Override
    public synchronized Optional<UnitPhoto> findById(UUID id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public synchronized List<UnitPhoto> findByUnit(UUID unitId) {
        return rows.values().stream().filter(photo -> photo.unitId().equals(unitId)).toList();
    }

    @Override
    public synchronized boolean existsByObjectKey(String objectKey) {
        return rows.values().stream().anyMatch(photo -> photo.objectKey().equals(objectKey));
    }
}
