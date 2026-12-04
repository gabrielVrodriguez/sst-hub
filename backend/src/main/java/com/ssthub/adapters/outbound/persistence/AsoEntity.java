package com.ssthub.adapters.outbound.persistence;

import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.ProfessionalConclusion;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/** JPA mapping of {@code aso}. Insert-only: every column is non-updatable. */
@Entity
@Table(name = "aso")
public class AsoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false, updatable = false)
    private Long examId;

    @Column(name = "employee_id", nullable = false, updatable = false)
    private Long employeeId;

    @Column(name = "company_id", nullable = false, updatable = false)
    private Long companyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_type", nullable = false, length = 20, updatable = false)
    private ExamType examType;

    @Column(name = "exam_date", nullable = false, updatable = false)
    private LocalDate examDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "conclusion", nullable = false, length = 10, updatable = false)
    private ProfessionalConclusion conclusion;

    @Column(name = "result_at", nullable = false, updatable = false)
    private Instant resultAt;

    @Column(name = "professional_id", nullable = false, length = 40, updatable = false)
    private String professionalId;

    @Column(name = "clinic_reference", nullable = false, length = 30, updatable = false)
    private String clinicReference;

    @Column(name = "employee_name", nullable = false, length = 150, updatable = false)
    private String employeeName;

    @Column(name = "job_title", nullable = false, length = 100, updatable = false)
    private String jobTitle;

    @Column(name = "department", nullable = false, length = 100, updatable = false)
    private String department;

    @Column(name = "company_legal_name", nullable = false, length = 150, updatable = false)
    private String companyLegalName;

    @Column(name = "company_cnpj", nullable = false, length = 14, columnDefinition = "char(14)", updatable = false)
    private String companyCnpj;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    protected AsoEntity() {
    }

    AsoEntity(Long examId, Long employeeId, Long companyId, ExamType examType, LocalDate examDate,
              ProfessionalConclusion conclusion, Instant resultAt, String professionalId, String clinicReference,
              String employeeName, String jobTitle, String department, String companyLegalName, String companyCnpj,
              Instant issuedAt) {
        this.examId = examId;
        this.employeeId = employeeId;
        this.companyId = companyId;
        this.examType = examType;
        this.examDate = examDate;
        this.conclusion = conclusion;
        this.resultAt = resultAt;
        this.professionalId = professionalId;
        this.clinicReference = clinicReference;
        this.employeeName = employeeName;
        this.jobTitle = jobTitle;
        this.department = department;
        this.companyLegalName = companyLegalName;
        this.companyCnpj = companyCnpj;
        this.issuedAt = issuedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getExamId() {
        return examId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public ExamType getExamType() {
        return examType;
    }

    public LocalDate getExamDate() {
        return examDate;
    }

    public ProfessionalConclusion getConclusion() {
        return conclusion;
    }

    public Instant getResultAt() {
        return resultAt;
    }

    public String getProfessionalId() {
        return professionalId;
    }

    public String getClinicReference() {
        return clinicReference;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    public String getCompanyCnpj() {
        return companyCnpj;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
