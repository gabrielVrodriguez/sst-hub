package com.ssthub.domain.company;

import com.ssthub.domain.Violations;
import com.ssthub.domain.document.Cnpj;

import java.util.Objects;

/**
 * A company whose occupational health is managed by SST Hub.
 *
 * <p>Invariants: legal name 2–150 characters, optional trade name up to 150 characters, and a CNPJ
 * that never changes after registration (there is deliberately no way to set it again).
 */
public class Company {

    static final int NAME_MAX = 150;

    private final Long id;
    private final Cnpj cnpj;
    private String legalName;
    private String tradeName;

    private Company(Long id, Cnpj cnpj, String legalName, String tradeName) {
        this.id = id;
        this.cnpj = cnpj;
        this.legalName = legalName;
        this.tradeName = tradeName;
    }

    /** Registers a new company; the identifier is assigned when it is persisted. */
    public static Company register(String legalName, String tradeName, Cnpj cnpj) {
        Objects.requireNonNull(cnpj, "cnpj");
        Company company = new Company(null, cnpj, null, null);
        company.applyNames(legalName, tradeName);
        return company;
    }

    /** Rebuilds a persisted company without re-running registration rules. */
    public static Company restore(Long id, Cnpj cnpj, String legalName, String tradeName) {
        return new Company(Objects.requireNonNull(id, "id"), Objects.requireNonNull(cnpj, "cnpj"), legalName, tradeName);
    }

    /** Updates the names; the CNPJ is immutable. */
    public void rename(String legalName, String tradeName) {
        applyNames(legalName, tradeName);
    }

    private void applyNames(String legalName, String tradeName) {
        Violations violations = new Violations();
        String validLegalName = violations.requireText("legalName", legalName, 2, NAME_MAX, "Razão social");
        String validTradeName = violations.optionalText("tradeName", tradeName, NAME_MAX, "Nome fantasia");
        violations.throwIfAny();
        this.legalName = validLegalName;
        this.tradeName = validTradeName;
    }

    public Long getId() {
        return id;
    }

    public Cnpj getCnpj() {
        return cnpj;
    }

    public String getLegalName() {
        return legalName;
    }

    /** Optional; {@code null} when not informed. */
    public String getTradeName() {
        return tradeName;
    }
}
