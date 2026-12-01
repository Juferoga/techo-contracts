package co.techo.contracts.unit.state;

import co.techo.contracts.platform.StateTransitions;
import co.techo.contracts.unit.UnitStatus;

public interface UnitState {

    default UnitStatus lease() {
        throw StateTransitions.rejected("La unidad no está disponible para arrendar.");
    }

    default UnitStatus release() {
        throw StateTransitions.rejected("La unidad no está arrendada.");
    }

    default UnitStatus sendToRepair() {
        throw StateTransitions.rejected("Solo una unidad disponible puede pasar a arreglo.");
    }

    default UnitStatus returnToService() {
        throw StateTransitions.rejected("Solo una unidad en arreglo puede volver a quedar disponible a mano.");
    }

    default UnitStatus markLeasedByHand() {
        throw StateTransitions.rejected("Una unidad solo queda arrendada al activar un contrato.");
    }
}
