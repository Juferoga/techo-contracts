package co.techo.contracts.building;

import java.util.UUID;

public record BuildingResponse(UUID id, String ownerUserId, String name, String address, String city, Campus campus) {

    static BuildingResponse from(Building building) {
        return new BuildingResponse(
                building.id(),
                building.ownerUserId(),
                building.name(),
                building.address(),
                building.city(),
                building.campus());
    }
}
