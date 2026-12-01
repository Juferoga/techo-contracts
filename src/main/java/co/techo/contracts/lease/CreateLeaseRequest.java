package co.techo.contracts.lease;

import co.techo.contracts.web.validation.Fields;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public record CreateLeaseRequest(
        String unitId,
        String tenantUserId,
        Long rentAmount,
        Integer paymentDay,
        LocalDate startDate,
        LocalDate endDate,
        List<GuarantorData> guarantors) {

    private static final int MAX_GUARANTORS = 5;
    private static final int LAST_PAYMENT_DAY = 28;
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    record Command(LeaseTerms terms, List<GuarantorData> guarantors) {
    }

    Command toCommand() {
        Fields fields = new Fields();
        UUID unit = fields.uuid("unitId", unitId);
        String tenant = fields.userId("tenantUserId", tenantUserId);
        long rent = fields.amount("rentAmount", rentAmount);
        int day = fields.integer("paymentDay", paymentDay, 1, LAST_PAYMENT_DAY);
        fields.required("startDate", startDate);
        fields.required("endDate", endDate);
        if (startDate != null && endDate != null && !endDate.isAfter(startDate)) {
            fields.reject("endDate", "Debe ser posterior a la fecha de inicio.");
        }
        List<GuarantorData> validated = guarantorData(fields);
        fields.verify();
        return new Command(new LeaseTerms(unit, tenant, rent, day, startDate, endDate), validated);
    }

    private List<GuarantorData> guarantorData(Fields fields) {
        List<GuarantorData> validated = new ArrayList<>();
        if (fields.required("guarantors", guarantors) == null) {
            return validated;
        }
        if (guarantors.size() > MAX_GUARANTORS) {
            fields.reject("guarantors", "Admite máximo " + MAX_GUARANTORS + " codeudores.");
            return validated;
        }
        for (int index = 0; index < guarantors.size(); index++) {
            String prefix = "guarantors[" + index + "]";
            GuarantorData guarantor = fields.required(prefix, guarantors.get(index));
            if (guarantor != null) {
                String email = fields.text(prefix + ".email", guarantor.email(), 254);
                if (email != null && !EMAIL.matcher(email).matches()) {
                    fields.reject(prefix + ".email", "Debe ser un correo válido.");
                }
                validated.add(new GuarantorData(
                        fields.text(prefix + ".fullName", guarantor.fullName(), 150),
                        fields.text(prefix + ".documentNumber", guarantor.documentNumber(), 30),
                        fields.text(prefix + ".phone", guarantor.phone(), 30),
                        email));
            }
        }
        return validated;
    }
}
