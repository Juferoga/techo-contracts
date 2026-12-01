package co.techo.contracts.lease.state;

import co.techo.contracts.lease.LeaseStatus;
import co.techo.contracts.platform.StateTransitions;

public interface LeaseState {

    default LeaseStatus activate() {
        throw StateTransitions.rejected("Solo un contrato en borrador se puede activar.");
    }

    default LeaseStatus terminate() {
        throw StateTransitions.rejected("Solo un contrato activo se puede terminar.");
    }

    default LeaseStatus expire() {
        throw StateTransitions.rejected("Solo un contrato activo puede vencer.");
    }

    default void requireRentAdjustable() {
        throw StateTransitions.rejected("Solo el canon de un contrato activo se puede incrementar.");
    }
}
