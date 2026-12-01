package co.techo.contracts.unit.photo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UnitPhotoRepository {

    void add(UnitPhoto photo);

    void remove(UnitPhoto photo);

    Optional<UnitPhoto> findById(UUID id);

    List<UnitPhoto> findByUnit(UUID unitId);

    boolean existsByObjectKey(String objectKey);
}
