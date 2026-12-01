package co.techo.contracts.lease;

import co.techo.contracts.lease.state.ActiveLease;
import co.techo.contracts.lease.state.DraftLease;
import co.techo.contracts.lease.state.ExpiredLease;
import co.techo.contracts.lease.state.LeaseState;
import co.techo.contracts.lease.state.TerminatedLease;

public enum LeaseStatus {
    DRAFT,
    ACTIVE,
    TERMINATED,
    EXPIRED;

    LeaseState state() {
        return switch (this) {
            case DRAFT -> new DraftLease();
            case ACTIVE -> new ActiveLease();
            case TERMINATED -> new TerminatedLease();
            case EXPIRED -> new ExpiredLease();
        };
    }
}
