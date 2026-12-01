package co.techo.contracts.unit.state;

import co.techo.contracts.unit.UnitStatus;

public final class LeasedUnit implements UnitState {

    @Override
    public UnitStatus release() {
        return UnitStatus.AVAILABLE;
    }
}
