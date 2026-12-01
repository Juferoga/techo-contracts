package co.techo.contracts.lease.state;

import co.techo.contracts.lease.LeaseStatus;

public final class DraftLease implements LeaseState {

    @Override
    public LeaseStatus activate() {
        return LeaseStatus.ACTIVE;
    }
}
