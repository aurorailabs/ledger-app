package com.ledger.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "payments")
public class Payment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "person_id", nullable = false)
    private Person person;
    
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private PaymentType type;
    
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "file_name")
    private String fileName;
    
    @Column(name = "file_path")
    private String filePath;
    
    @Column(name = "file_content_type")
    private String fileContentType;
    
    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;
    
    @Column(name = "payment_date")
    private LocalDate paymentDate;
    
    @Column(name = "balance_after", precision = 19, scale = 2)
    private BigDecimal balanceAfter;
    
    @Column(name = "item_type")
    private String itemType;
    
    @Column(name = "item_image_name")
    private String itemImageName;
    
    @Column(name = "item_image_path")
    private String itemImagePath;
    
    @Column(name = "item_image_content_type")
    private String itemImageContentType;
    
    @Column(name = "grams", precision = 19, scale = 3)
    private BigDecimal grams;
    
    @Column(name = "receipt_number", length = 10)
    private String receiptNumber;
    
    @Column(name = "note1", length = 15)
    private String note1;
    
    @Column(name = "note2", columnDefinition = "TEXT")
    private String note2;
    
    @Column(name = "status", length = 10)
    private String status;
    
    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ReceiptFile> receiptFiles;
    
    public Payment() {
        this.transactionDate = LocalDateTime.now();
    }
    
    public Payment(Person person, PaymentType type, BigDecimal amount, String fileName, String filePath, String fileContentType) {
        this.person = person;
        this.type = type;
        this.amount = amount;
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileContentType = fileContentType;
        this.transactionDate = LocalDateTime.now();
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Person getPerson() {
        return person;
    }
    
    public void setPerson(Person person) {
        this.person = person;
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
    
    public String getFilePath() {
        return filePath;
    }
    
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }
    
    public String getFileContentType() {
        return fileContentType;
    }
    
    public void setFileContentType(String fileContentType) {
        this.fileContentType = fileContentType;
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
    
    public String getItemImagePath() {
        return itemImagePath;
    }
    
    public void setItemImagePath(String itemImagePath) {
        this.itemImagePath = itemImagePath;
    }
    
    public String getItemImageContentType() {
        return itemImageContentType;
    }
    
    public void setItemImageContentType(String itemImageContentType) {
        this.itemImageContentType = itemImageContentType;
    }
    
    public BigDecimal getGrams() {
        return grams;
    }
    
    public void setGrams(BigDecimal grams) {
        this.grams = grams;
    }
    
    public List<ReceiptFile> getReceiptFiles() {
        return receiptFiles;
    }
    
    public void setReceiptFiles(List<ReceiptFile> receiptFiles) {
        this.receiptFiles = receiptFiles;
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

