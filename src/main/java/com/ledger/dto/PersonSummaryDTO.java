package com.ledger.dto;

import com.ledger.entity.PersonType;
import com.ledger.entity.PaymentType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PersonSummaryDTO {
    private Long personId;
    private String personName;
    private PersonType personType;
    private PaymentType lastPaymentType;
    private BigDecimal amount;
    private String reportFile;
    private Long paymentId;
    private LocalDateTime paymentDate;
    private String phoneNumber;
    private String district;
    private String city;
    private BigDecimal goldBalance;
    private Boolean hasPayments;
    
    public PersonSummaryDTO() {
    }
    
    public PersonSummaryDTO(Long personId, String personName, PersonType personType, 
                           PaymentType lastPaymentType, BigDecimal amount, String reportFile,
                           Long paymentId, LocalDateTime paymentDate) {
        this.personId = personId;
        this.personName = personName;
        this.personType = personType;
        this.lastPaymentType = lastPaymentType;
        this.amount = amount;
        this.reportFile = reportFile;
        this.paymentId = paymentId;
        this.paymentDate = paymentDate;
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
    
    public PersonType getPersonType() {
        return personType;
    }
    
    public void setPersonType(PersonType personType) {
        this.personType = personType;
    }
    
    public PaymentType getLastPaymentType() {
        return lastPaymentType;
    }
    
    public void setLastPaymentType(PaymentType lastPaymentType) {
        this.lastPaymentType = lastPaymentType;
    }
    
    public BigDecimal getAmount() {
        return amount;
    }
    
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
    
    public String getReportFile() {
        return reportFile;
    }
    
    public void setReportFile(String reportFile) {
        this.reportFile = reportFile;
    }
    
    public Long getPaymentId() {
        return paymentId;
    }
    
    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }
    
    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }
    
    public void setPaymentDate(LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }
    
    public String getPhoneNumber() {
        return phoneNumber;
    }
    
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
    
    public String getDistrict() {
        return district;
    }
    
    public void setDistrict(String district) {
        this.district = district;
    }
    
    public String getCity() {
        return city;
    }
    
    public void setCity(String city) {
        this.city = city;
    }
    
    public BigDecimal getGoldBalance() {
        return goldBalance;
    }
    
    public void setGoldBalance(BigDecimal goldBalance) {
        this.goldBalance = goldBalance;
    }
    
    public Boolean getHasPayments() {
        return hasPayments;
    }
    
    public void setHasPayments(Boolean hasPayments) {
        this.hasPayments = hasPayments;
    }
}

