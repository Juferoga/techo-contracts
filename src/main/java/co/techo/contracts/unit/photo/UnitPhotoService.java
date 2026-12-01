package co.techo.contracts.unit.photo;

import co.techo.commons.error.ConflictException;
import co.techo.commons.error.NotFoundException;
import co.techo.contracts.platform.UnitOfWork;
import co.techo.contracts.storage.FileType;
import co.techo.contracts.storage.ObjectKeys;
import co.techo.contracts.storage.ObjectStorage;
import co.techo.contracts.storage.Upload;
import co.techo.contracts.unit.UnitRepository;
import co.techo.contracts.unit.UnitService;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.jboss.logging.Logger;

@ApplicationScoped
public class UnitPhotoService {

    public static final String NOT_FOUND = "La foto no existe.";

    private static final Logger LOG = Logger.getLogger(UnitPhotoService.class);

    private final UnitOfWork unitOfWork;
    private final UnitRepository units;
    private final UnitPhotoRepository photos;
    private final ObjectStorage storage;
    private final Clock clock;

    public UnitPhotoService(
            UnitOfWork unitOfWork,
            UnitRepository units,
            UnitPhotoRepository photos,
            ObjectStorage storage,
            Clock clock) {
        this.unitOfWork = unitOfWork;
        this.units = units;
        this.photos = photos;
        this.storage = storage;
        this.clock = clock;
    }

    public Upload requestUpload(UUID unitId, FileType type) {
        unitOfWork.run(() -> requireUnit(unitId));
        return storage.presignUpload(ObjectKeys.unitPhoto(unitId, type), type.contentType());
    }

    public PhotoView register(UUID unitId, String objectKey, FileType type) {
        UnitPhoto photo = unitOfWork.execute(() -> {
            requireUnit(unitId);
            ObjectKeys.requireUnitPhoto(objectKey, unitId, type);
            if (photos.existsByObjectKey(objectKey)) {
                throw new ConflictException("Esa foto ya está registrada.");
            }
            UnitPhoto created = new UnitPhoto(
                    UUID.randomUUID(), unitId, objectKey, type.contentType(), OffsetDateTime.now(clock));
            photos.add(created);
            return created;
        });
        return view(photo);
    }

    public List<PhotoView> photosOf(UUID unitId) {
        return unitOfWork.execute(() -> photos.findByUnit(unitId)).stream().map(this::view).toList();
    }

    public void delete(UUID unitId, UUID photoId) {
        String objectKey = unitOfWork.execute(() -> {
            UnitPhoto photo = photos.findById(photoId)
                    .filter(candidate -> candidate.unitId().equals(unitId))
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND));
            photos.remove(photo);
            return photo.objectKey();
        });
        try {
            storage.delete(objectKey);
        } catch (RuntimeException failure) {
            LOG.warnf("El archivo %s quedo sin borrar: %s", objectKey, failure.getMessage());
        }
    }

    private void requireUnit(UUID unitId) {
        if (units.findById(unitId).isEmpty()) {
            throw new NotFoundException(UnitService.NOT_FOUND);
        }
    }

    private PhotoView view(UnitPhoto photo) {
        return new PhotoView(photo.id(), storage.presignDownload(photo.objectKey()).url(), photo.contentType());
    }
}
