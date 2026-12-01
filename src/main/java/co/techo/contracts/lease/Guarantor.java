package co.techo.contracts.lease;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "guarantors")
public class Guarantor {

    @Id
    private UUID id;

    @Column(name = "lease_id", nullable = false, updatable = false)
    private UUID leaseId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "document_number", nullable = false)
    private String documentNumber;

    @Column(nullable = false)
    private String phone;

    @Column(nullable = false)
    private String email;

    protected Guarantor() {
    }

    public Guarantor(UUID id, UUID leaseId, GuarantorData data) {
        this.id = id;
        this.leaseId = leaseId;
        this.fullName = data.fullName();
        this.documentNumber = data.documentNumber();
        this.phone = data.phone();
        this.email = data.email();
    }

    public UUID leaseId() {
        return leaseId;
    }

    public GuarantorData data() {
        return new GuarantorData(fullName, documentNumber, phone, email);
    }
}
