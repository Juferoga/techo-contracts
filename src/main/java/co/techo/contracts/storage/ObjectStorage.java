package co.techo.contracts.storage;

public interface ObjectStorage {

    Upload presignUpload(String objectKey, String contentType);

    PresignedUrl presignDownload(String objectKey);

    void delete(String objectKey);
}
