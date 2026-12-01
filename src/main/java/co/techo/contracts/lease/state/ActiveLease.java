package co.techo.contracts.lease.state;

import co.techo.contracts.lease.LeaseStatus;

public final class ActiveLease implements LeaseState {

    @Override
    public LeaseStatus terminate() {
        return LeaseStatus.TERMINATED;
    }

    @Override
    public LeaseStatus expire() {
        return LeaseStatus.EXPIRED;
    }

    @Override
    public void requireRentAdjustable() {
    }
}
