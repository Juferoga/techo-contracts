package co.techo.contracts.unit.state;

import co.techo.contracts.unit.UnitStatus;

public final class AvailableUnit implements UnitState {

    @Override
    public UnitStatus lease() {
        return UnitStatus.LEASED;
    }

    @Override
    public UnitStatus sendToRepair() {
        return UnitStatus.UNDER_REPAIR;
    }
}
