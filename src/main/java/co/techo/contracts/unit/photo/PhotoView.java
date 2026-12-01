package co.techo.contracts.unit.photo;

import java.util.UUID;

public record PhotoView(UUID id, String url, String contentType) {
}
