package co.techo.contracts.platform;

import co.techo.commons.error.ConflictException;

public final class StateTransitions {

    public static final String CODE = "INVALID_STATE_TRANSITION";

    private StateTransitions() {
    }

    public static ConflictException rejected(String detail) {
        return new ConflictException(CODE, detail);
    }
}
