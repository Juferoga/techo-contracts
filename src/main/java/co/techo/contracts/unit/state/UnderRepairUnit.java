package co.techo.contracts.unit.state;

import co.techo.contracts.unit.UnitStatus;

public final class UnderRepairUnit implements UnitState {

    @Override
    public UnitStatus returnToService() {
        return UnitStatus.AVAILABLE;
    }
}
