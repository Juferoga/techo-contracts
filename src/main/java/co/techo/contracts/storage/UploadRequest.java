package co.techo.contracts.storage;

import co.techo.contracts.web.validation.Fields;
import java.util.Set;

public record UploadRequest(String fileName, String contentType) {

    public static final int MAX_FILE_NAME = 200;

    public FileType fileType(Set<FileType> allowed) {
        Fields fields = new Fields();
        fields.text("fileName", fileName, MAX_FILE_NAME);
        FileType type = FileType.require(fields, "contentType", contentType, allowed);
        fields.verify();
        return type;
    }
}
