package com.ledger.dto;

import com.ledger.entity.PaymentType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PaymentDTO {
    private Long id;
    private Long personId;
    private String personName;
    private PaymentType type;
    private BigDecimal amount;
    private String fileName;
    private LocalDateTime transactionDate;
    private LocalDate paymentDate;
    private BigDecimal balanceAfter;
    private String itemType;
    private String itemImageName;
    private BigDecimal grams;
    private String receiptNumber;
    private String note1;
    private String note2;
    private String status;
    private List<ReceiptFileDTO> receiptFiles;
    private String phoneNumber;
    
    public PaymentDTO() {
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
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
    
    public PaymentType getType() {
        return type;
    }
    
    public void setType(PaymentType type) {
        this.type = type;
    }
    
    public BigDecimal getAmount() {
        return amount;
    }
    
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
    
    public String getFileName() {
        return fileName;
    }
    
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
    
    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }
    
    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }
    
    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }
    
    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }
    
    public String getItemType() {
        return itemType;
    }
    
    public void setItemType(String itemType) {
        this.itemType = itemType;
    }
    
    public String getItemImageName() {
        return itemImageName;
    }
    
    public void setItemImageName(String itemImageName) {
        this.itemImageName = itemImageName;
    }
    
    public BigDecimal getGrams() {
        return grams;
    }
    
    public void setGrams(BigDecimal grams) {
        this.grams = grams;
    }
    
    public List<ReceiptFileDTO> getReceiptFiles() {
        return receiptFiles;
    }
    
    public void setReceiptFiles(List<ReceiptFileDTO> receiptFiles) {
        this.receiptFiles = receiptFiles;
    }
    
    public String getPhoneNumber() {
        return phoneNumber;
    }
    
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
    
    public String getReceiptNumber() {
        return receiptNumber;
    }
    
    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }
    
    public String getNote1() {
        return note1;
    }
    
    public void setNote1(String note1) {
        this.note1 = note1;
    }
    
    public String getNote2() {
        return note2;
    }
    
    public void setNote2(String note2) {
        this.note2 = note2;
    }
    
    public LocalDate getPaymentDate() {
        return paymentDate;
    }
    
    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
}

