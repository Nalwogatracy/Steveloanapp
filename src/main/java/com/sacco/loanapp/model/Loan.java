
package com.sacco.loanapp.model;


import com.sacco.loanapp.config.LoanRates;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;


@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "member_id")
    private User member;
    
    @Column(nullable = false)
    private BigDecimal outstandingBalance;
   
    @Column(precision = 15, scale = 2)
    private BigDecimal totalRepayment;

    @Column(precision = 15, scale = 2)
    private BigDecimal monthlyInstallment;
    
    @Column(nullable = false)
    private String loanType; // PERSONAL, BUSINESS, EMERGENCY, EDUCATION

    @Column(length = 500)
    private String purpose;

    @Column(length = 500)
    private String collateral;
    
   
    /* ================= GUARANTOR ================= */

    private String guarantorName;
    private String guarantorPhone;
    private String guarantorId;
    private String guarantorRelationship;

    public BigDecimal getTotalRepayment() {
        return totalRepayment;
    }

    public void setTotalRepayment(BigDecimal totalRepayment) {
        this.totalRepayment = totalRepayment;
    }

    public BigDecimal getMonthlyInstallment() {
        return monthlyInstallment;
    }

    public void setMonthlyInstallment(BigDecimal monthlyInstallment) {
        this.monthlyInstallment = monthlyInstallment;
    }

    public String getLoanType() {
        return loanType;
    }

    public void setLoanType(String loanType) {
        this.loanType = loanType;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public String getCollateral() {
        return collateral;
    }

    public void setCollateral(String collateral) {
        this.collateral = collateral;
    }

    public String getGuarantorName() {
        return guarantorName;
    }

    public void setGuarantorName(String guarantorName) {
        this.guarantorName = guarantorName;
    }

    public String getGuarantorPhone() {
        return guarantorPhone;
    }

    public void setGuarantorPhone(String guarantorPhone) {
        this.guarantorPhone = guarantorPhone;
    }

    public String getGuarantorId() {
        return guarantorId;
    }

    public void setGuarantorId(String guarantorId) {
        this.guarantorId = guarantorId;
    }

    public String getGuarantorRelationship() {
        return guarantorRelationship;
    }

    public void setGuarantorRelationship(String guarantorRelationship) {
        this.guarantorRelationship = guarantorRelationship;
    }

    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    public void setDisbursementDate(LocalDate disbursementDate) {
        this.disbursementDate = disbursementDate;
    }

    public LocalDate getFirstRepaymentDate() {
        return firstRepaymentDate;
    }

    public void setFirstRepaymentDate(LocalDate firstRepaymentDate) {
        this.firstRepaymentDate = firstRepaymentDate;
    }
    
    @Column(nullable = false)
    private LocalDate disbursementDate;

    @Column(nullable = false)
    private LocalDate firstRepaymentDate;


    public BigDecimal getOutstandingBalance() {
        return outstandingBalance;
    }

    public void setOutstandingBalance(BigDecimal outstandingBalance) {
        this.outstandingBalance = outstandingBalance;
    }


    private BigDecimal amount;
    

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getMember() {
        return member;
    }

    public void setMember(User member) {
        this.member = member;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public List<Repayment> getRepayments() {
        return repayments;
    }

    public void setRepayments(List<Repayment> repayments) {
        this.repayments = repayments;
    }
    private LocalDate startDate;
    private LocalDate dueDate;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }
    
    public enum LoanStatus {
        PENDING,
        APPROVED,
        REJECTED
    }
    @PrePersist
    public void onCreate() {
        if (outstandingBalance == null) {
            this.outstandingBalance = BigDecimal.ZERO;
        }
    }
    @Transient
    public BigDecimal getInterestRate() {
        return LoanRates.INTEREST_RATE;
    }
    @Transient
    public long getLoanTerm() {
        if (startDate == null || dueDate == null) return 0;
        return ChronoUnit.MONTHS.between(startDate, dueDate);
    }
    @Transient
        public LocalDate getLastPaymentDate() {
            if (monthlyInstallment == null || monthlyInstallment.compareTo(BigDecimal.ZERO) == 0) {
                return null;
            }
            // How many installments have been paid
            BigDecimal paidAmount = getPaidAmount(); // you already have this
            int installmentsPaid = paidAmount.divide(monthlyInstallment, RoundingMode.DOWN).intValue();

            // Last payment date = first repayment date + (installmentsPaid - 1) months
            if (firstRepaymentDate == null || installmentsPaid <= 0) return null;
            return firstRepaymentDate.plusMonths(installmentsPaid - 1L);
        }


    /*@Transient
    public String getUiStatus() {
        if (status == LoanStatus.PENDING) return "pending";
        if (status == LoanStatus.REJECTED) return "rejected";

        if (status == LoanStatus.APPROVED) {
            if (dueDate.isBefore(LocalDate.now())) return "overdue";
            return "active";
        }

        return "completed";
    } */
    
        @Transient
        public java.util.Date getDisbursementDateForReport() {
            if (disbursementDate == null) return null;
            return java.util.Date.from(disbursementDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        }

        @Transient
        public java.util.Date getFirstRepaymentDateForReport() {
            if (firstRepaymentDate == null) return null;
            return java.util.Date.from(firstRepaymentDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        }
        @Transient
    public Double getAmountForReport() {
        return amount != null ? amount.doubleValue() : null;
    }

    @Transient
    public Double getBalanceForReport() {
        return outstandingBalance != null ? outstandingBalance.doubleValue() : null;
    }

    @Transient
    public Double getInterestForReport() {
        return LoanRates.INTEREST_RATE != null ? LoanRates.INTEREST_RATE.doubleValue() : null;
    }

    @Transient
    public String getUiApprovalStatus() {
        return status.name().toLowerCase(); // pending, approved, rejected
    }
    
    @Transient
    public LocalDate getNextDueDate() {
        if (firstRepaymentDate == null || monthlyInstallment == null || monthlyInstallment.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        BigDecimal paid = getPaidAmount();
        int installmentsPaid = paid.divide(monthlyInstallment, RoundingMode.DOWN).intValue();
        return firstRepaymentDate.plusMonths(installmentsPaid);
    }

    
    @Transient
    public String getUiLifecycleStatus() {

        if (status != LoanStatus.APPROVED) return null;

        if (outstandingBalance == null || outstandingBalance.compareTo(BigDecimal.ZERO) <= 0) {
            return "completed";
        }

        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            return "overdue";
        }

        return "active";
    }

    @Transient
    public String getUiStatus() {
        if (status == LoanStatus.APPROVED) {
            return getUiLifecycleStatus();
        }
        return getUiApprovalStatus();
    }


    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL)
    private List<Repayment> repayments;

    // Calculate remaining days until due date
    public long getTotalDays() {
    if (startDate == null || dueDate == null) return 0;
    return ChronoUnit.DAYS.between(startDate, dueDate);
    }
    
   public long getRemainingDays() {
    if (dueDate == null) return 0;
    long days = ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
    return Math.max(days, 0);
    }
    public int getProgressPercentage() {
    long total = getTotalDays();
    if (total == 0) return 100;

    long remaining = getRemainingDays();
    return (int) (100 - (remaining * 100 / total));
    }
    @Transient
    public BigDecimal getPaidAmount() {
        if (totalRepayment == null || outstandingBalance == null) {
            return BigDecimal.ZERO;
        }
        return totalRepayment.subtract(outstandingBalance);
    }
    
    
    @Transient
    public BigDecimal getTotalPaid() {
        return repayments == null ? BigDecimal.ZERO :
               repayments.stream()
                         .map(Repayment::getAmount)
                         .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    
}
