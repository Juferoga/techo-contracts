package co.techo.contracts.unit;

import co.techo.contracts.unit.state.AvailableUnit;
import co.techo.contracts.unit.state.LeasedUnit;
import co.techo.contracts.unit.state.UnderRepairUnit;
import co.techo.contracts.unit.state.UnitState;

public enum UnitStatus {
    AVAILABLE,
    LEASED,
    UNDER_REPAIR;

    UnitState state() {
        return switch (this) {
            case AVAILABLE -> new AvailableUnit();
            case LEASED -> new LeasedUnit();
            case UNDER_REPAIR -> new UnderRepairUnit();
        };
    }
}
