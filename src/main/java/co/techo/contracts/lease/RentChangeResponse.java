package co.techo.contracts.lease;

import java.time.LocalDate;

public record RentChangeResponse(int ipcYear, LocalDate effectiveDate, long previousAmount, long newAmount) {

    static RentChangeResponse from(RentChange change) {
        return new RentChangeResponse(
                change.ipcYear(), change.effectiveDate(), change.previousAmount(), change.newAmount());
    }
}
