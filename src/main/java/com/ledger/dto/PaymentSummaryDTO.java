package com.ledger.dto;

import java.math.BigDecimal;
import java.util.List;

public class PaymentSummaryDTO {
    private Long personId;
    private String personName;
    private List<PaymentDTO> payments;
    private long creditCount;
    private long debitCount;
    private BigDecimal totalCredits;
    private BigDecimal totalDebits;
    private BigDecimal balance;
    private BigDecimal goldBalance;
    // SILVER - Commented out
    // private BigDecimal silverBalance;
    private long goldCount;
    // SILVER - Commented out
    // private long silverCount;
    
    public PaymentSummaryDTO() {
    }
    
    public PaymentSummaryDTO(Long personId, String personName, List<PaymentDTO> payments,
                           long creditCount, long debitCount, BigDecimal totalCredits,
                           BigDecimal totalDebits, BigDecimal balance) {
        this.personId = personId;
        this.personName = personName;
        this.payments = payments;
        this.creditCount = creditCount;
        this.debitCount = debitCount;
        this.totalCredits = totalCredits;
        this.totalDebits = totalDebits;
        this.balance = balance;
        this.goldBalance = BigDecimal.ZERO;
        // SILVER - Commented out
        // this.silverBalance = BigDecimal.ZERO;
    }
    
    // Getters and Setters
    public Long getPersonId() {
        return personId;
    }
    
    public void setPersonId(Long personId) {
        this.personId = personId;
    }
    
    public String getPersonName() {
        return personName;
    }
    
    public void setPersonName(String personName) {
        this.personName = personName;
    }
    
    public List<PaymentDTO> getPayments() {
        return payments;
    }
    
    public void setPayments(List<PaymentDTO> payments) {
        this.payments = payments;
    }
    
    public long getCreditCount() {
        return creditCount;
    }
    
    public void setCreditCount(long creditCount) {
        this.creditCount = creditCount;
    }
    
    public long getDebitCount() {
        return debitCount;
    }
    
    public void setDebitCount(long debitCount) {
        this.debitCount = debitCount;
    }
    
    public BigDecimal getTotalCredits() {
        return totalCredits;
    }
    
    public void setTotalCredits(BigDecimal totalCredits) {
        this.totalCredits = totalCredits;
    }
    
    public BigDecimal getTotalDebits() {
        return totalDebits;
    }
    
    public void setTotalDebits(BigDecimal totalDebits) {
        this.totalDebits = totalDebits;
    }
    
    public BigDecimal getBalance() {
        return balance;
    }
    
    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
    
    public BigDecimal getGoldBalance() {
        return goldBalance;
    }
    
    public void setGoldBalance(BigDecimal goldBalance) {
        this.goldBalance = goldBalance;
    }
    
    // SILVER - Commented out
    // public BigDecimal getSilverBalance() {
    //     return silverBalance;
    // }
    // 
    // public void setSilverBalance(BigDecimal silverBalance) {
    //     this.silverBalance = silverBalance;
    // }
    
    public long getGoldCount() {
        return goldCount;
    }
    
    public void setGoldCount(long goldCount) {
        this.goldCount = goldCount;
    }
    
    // SILVER - Commented out
    // public long getSilverCount() {
    //     return silverCount;
    // }
    // 
    // public void setSilverCount(long silverCount) {
    //     this.silverCount = silverCount;
    // }
}

