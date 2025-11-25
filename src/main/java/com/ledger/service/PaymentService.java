package com.ledger.service;

import com.ledger.dto.PaymentDTO;
import com.ledger.dto.PaymentSummaryDTO;
import com.ledger.entity.Payment;
import com.ledger.entity.PaymentType;
import com.ledger.entity.Person;
import com.ledger.repository.PaymentRepository;
import com.ledger.repository.PersonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PaymentService {
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private PersonRepository personRepository;
    
    @Autowired
    private com.ledger.repository.ReceiptFileRepository receiptFileRepository;
    
    @Value("${file.upload-dir}")
    private String uploadDir;
    
    public PaymentDTO createPayment(Long personId, PaymentType type, BigDecimal amount, 
                                    String itemType, BigDecimal grams, List<MultipartFile> receiptFiles) throws IOException {
        System.out.println("=== Payment Service Debug ===");
        System.out.println("Service received itemType: '" + itemType + "'");
        System.out.println("Service received receiptFiles count: " + (receiptFiles != null ? receiptFiles.size() : 0));
        
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        // Create payment (without file for now, we'll handle receipt files separately)
        Payment payment = new Payment();
        payment.setPerson(person);
        payment.setType(type);
        payment.setAmount(amount);
        
        // Set itemType (required field, so it should always have a value)
        if (itemType == null || itemType.trim().isEmpty()) {
            throw new RuntimeException("Item Type is required but was null or empty");
        }
        payment.setItemType(itemType.trim());
        System.out.println("✓ Setting itemType to: '" + itemType.trim() + "'");
        
        // Set grams if provided (for GOLD)
        if (grams != null && grams.compareTo(BigDecimal.ZERO) > 0) {
            payment.setGrams(grams);
            System.out.println("✓ Setting grams: " + grams);
        }
        
        // Calculate balance after this transaction
        BigDecimal currentBalance = paymentRepository.calculateTotalBalance(person);
        BigDecimal newBalance = type == PaymentType.CREDIT 
            ? currentBalance.add(amount) 
            : currentBalance.subtract(amount);
        payment.setBalanceAfter(newBalance);
        
        // Save payment first to get the ID
        Payment savedPayment = paymentRepository.save(payment);
        
        // Save receipt files if provided
        if (receiptFiles != null && !receiptFiles.isEmpty()) {
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            List<com.ledger.entity.ReceiptFile> savedReceiptFiles = new ArrayList<>();
            
            for (MultipartFile receiptFile : receiptFiles) {
                if (receiptFile != null && !receiptFile.isEmpty()) {
                    String fileName = receiptFile.getOriginalFilename();
                    String fileContentType = receiptFile.getContentType();
                    
                    // Generate unique filename
                    String uniqueFileName = UUID.randomUUID().toString() + "_" + fileName;
                    String filePath = uploadPath.resolve(uniqueFileName).toString();
                    
                    // Save file
                    Files.copy(receiptFile.getInputStream(), Paths.get(filePath));
                    
                    // Create ReceiptFile entity
                    com.ledger.entity.ReceiptFile receiptFileEntity = new com.ledger.entity.ReceiptFile(
                        savedPayment, fileName, filePath, fileContentType
                    );
                    savedReceiptFiles.add(receiptFileRepository.save(receiptFileEntity));
                }
            }
            
            savedPayment.setReceiptFiles(savedReceiptFiles);
            System.out.println("✓ Saved " + savedReceiptFiles.size() + " receipt files");
        }
        
        return convertToDTO(savedPayment);
    }
    
    public List<PaymentDTO> getPaymentsByPerson(Long personId) {
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        return paymentRepository.findByPersonOrderByTransactionDateDesc(person).stream()
            .map(payment -> {
                // Initialize receiptFiles if lazy loaded
                try {
                    List<com.ledger.entity.ReceiptFile> receiptFiles = payment.getReceiptFiles();
                    if (receiptFiles != null) {
                        receiptFiles.size(); // Force initialization
                        System.out.println("Payment ID " + payment.getId() + " receiptFiles initialized, count: " + receiptFiles.size());
                    } else {
                        System.out.println("Payment ID " + payment.getId() + " receiptFiles is null");
                    }
                } catch (Exception e) {
                    System.err.println("Error initializing receiptFiles for payment " + payment.getId() + ": " + e.getMessage());
                }
                return convertToDTO(payment);
            })
            .collect(Collectors.toList());
    }
    
    public byte[] getFile(Long paymentId) throws IOException {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new RuntimeException("Payment not found with id: " + paymentId));
        
        if (payment.getFilePath() == null) {
            throw new RuntimeException("File not found for payment: " + paymentId);
        }
        
        Path filePath = Paths.get(payment.getFilePath());
        return Files.readAllBytes(filePath);
    }
    
    public PaymentDTO getPaymentById(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new RuntimeException("Payment not found with id: " + paymentId));
        return convertToDTO(payment);
    }
    
    public PaymentDTO getLatestPaymentByPerson(Long personId) {
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        List<Payment> payments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
        if (payments.isEmpty() || payments.get(0).getFilePath() == null) {
            return null;
        }
        
        return convertToDTO(payments.get(0));
    }
    
    public byte[] getItemImage(Long paymentId) throws IOException {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new RuntimeException("Payment not found with id: " + paymentId));
        
        if (payment.getItemImagePath() == null) {
            throw new RuntimeException("Item image not found for payment: " + paymentId);
        }
        
        Path imagePath = Paths.get(payment.getItemImagePath());
        return Files.readAllBytes(imagePath);
    }
    
    public byte[] getReceiptFile(Long receiptFileId) throws IOException {
        com.ledger.entity.ReceiptFile receiptFile = receiptFileRepository.findById(receiptFileId)
            .orElseThrow(() -> new RuntimeException("Receipt file not found with id: " + receiptFileId));
        
        if (receiptFile.getFilePath() == null) {
            throw new RuntimeException("Receipt file path not found for id: " + receiptFileId);
        }
        
        Path filePath = Paths.get(receiptFile.getFilePath());
        return Files.readAllBytes(filePath);
    }
    
    public com.ledger.entity.ReceiptFile getReceiptFileEntity(Long receiptFileId) {
        return receiptFileRepository.findById(receiptFileId)
            .orElseThrow(() -> new RuntimeException("Receipt file not found with id: " + receiptFileId));
    }
    
    public Map<String, Object> getPaymentHistoryByDateRange(Long personId, LocalDate fromDate, LocalDate toDate) {
        System.out.println("getPaymentHistoryByDateRange called: personId=" + personId + ", fromDate=" + fromDate + ", toDate=" + toDate);
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate.atTime(LocalTime.MAX);
        System.out.println("Date range: fromDateTime=" + fromDateTime + ", toDateTime=" + toDateTime);
        
        // First check if there are ANY payments for this person (for debugging) - try both methods
        List<Payment> allPersonPayments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
        List<Payment> allPersonPaymentsNative = paymentRepository.findAllByPersonIdNative(personId);
        
        System.out.println("=== DEBUG: Total payments for person " + personId + " (JPQL, without date filter): " + allPersonPayments.size() + " ===");
        System.out.println("=== DEBUG: Total payments for person " + personId + " (Native SQL, without date filter): " + allPersonPaymentsNative.size() + " ===");
        
        // Use native query result if it finds more
        if (allPersonPaymentsNative.size() > allPersonPayments.size()) {
            System.out.println("=== DEBUG: WARNING - Native query found more payments! Using native results. ===");
            allPersonPayments = allPersonPaymentsNative;
        }
        
        if (allPersonPayments.size() > 0) {
            System.out.println("=== DEBUG: Sample payment dates (first 5): ===");
            allPersonPayments.stream().limit(5).forEach(p -> {
                boolean isAfterFrom = p.getTransactionDate().isAfter(fromDateTime) || p.getTransactionDate().isEqual(fromDateTime);
                boolean isBeforeTo = p.getTransactionDate().isBefore(toDateTime) || p.getTransactionDate().isEqual(toDateTime);
                System.out.println("  Payment ID " + p.getId() + ": transactionDate=" + p.getTransactionDate() + 
                    ", isAfter/Equal(fromDateTime)=" + isAfterFrom + 
                    ", isBefore/Equal(toDateTime)=" + isBeforeTo +
                    ", inRange=" + (isAfterFrom && isBeforeTo));
            });
            // Show date range
            if (allPersonPayments.size() > 0) {
                LocalDateTime earliestDate = allPersonPayments.get(allPersonPayments.size() - 1).getTransactionDate();
                LocalDateTime latestDate = allPersonPayments.get(0).getTransactionDate();
                System.out.println("=== DEBUG: Payment date range in DB: " + earliestDate + " to " + latestDate + " ===");
                System.out.println("=== DEBUG: Query date range: " + fromDateTime + " to " + toDateTime + " ===");
            }
        } else {
            System.out.println("=== DEBUG: No payments found for person " + personId + " at all ===");
        }
        
        // Try both JPQL and native query to see if there's a difference
        List<Payment> payments = paymentRepository.findByPersonAndDateRange(person, fromDateTime, toDateTime);
        System.out.println("=== DEBUG: Found " + payments.size() + " payments using JPQL query ===");
        
        // Also try native query to verify
        List<Payment> paymentsNative = paymentRepository.findByPersonAndDateRangeNative(personId, fromDateTime, toDateTime);
        System.out.println("=== DEBUG: Found " + paymentsNative.size() + " payments using native SQL query ===");
        
        // Use native query result if JPQL returns empty but native doesn't
        if (payments.isEmpty() && !paymentsNative.isEmpty()) {
            System.out.println("=== DEBUG: WARNING - JPQL returned empty but native query found payments! Using native query results. ===");
            payments = paymentsNative;
        } else if (!payments.isEmpty() && paymentsNative.isEmpty()) {
            System.out.println("=== DEBUG: WARNING - Native query returned empty but JPQL found payments! ===");
        } else if (payments.size() != paymentsNative.size()) {
            System.out.println("=== DEBUG: WARNING - Query result mismatch! JPQL: " + payments.size() + ", Native: " + paymentsNative.size() + " ===");
            // Use the one with more results
            if (paymentsNative.size() > payments.size()) {
                payments = paymentsNative;
            }
        }
        
        // If still no payments found, try without date filter as a last resort (for debugging)
        if (payments.isEmpty() && allPersonPayments.size() > 0) {
            System.out.println("=== DEBUG: No payments in date range, but " + allPersonPayments.size() + " payments exist. Showing all payments. ===");
            payments = allPersonPayments;
        }
        
        System.out.println("=== DEBUG: Final payment count: " + payments.size() + " ===");
        
        List<PaymentDTO> paymentDTOs = payments.stream()
            .map(payment -> {
                // Initialize receiptFiles if lazy loaded
                try {
                    if (payment.getReceiptFiles() != null) {
                        payment.getReceiptFiles().size(); // Force initialization
                    }
                } catch (Exception e) {
                    System.err.println("Error initializing receiptFiles for payment " + payment.getId() + ": " + e.getMessage());
                }
                PaymentDTO dto = convertToDTO(payment);
                System.out.println("Converted payment ID " + payment.getId() + " to DTO: personName=" + dto.getPersonName() + ", phoneNumber=" + dto.getPhoneNumber());
                return dto;
            })
            .collect(Collectors.toList());
        
        System.out.println("Converted " + paymentDTOs.size() + " payments to DTOs");
        
        long creditCount = paymentDTOs.stream()
            .filter(p -> p.getType() == PaymentType.CREDIT)
            .count();
        
        long debitCount = paymentDTOs.stream()
            .filter(p -> p.getType() == PaymentType.DEBIT)
            .count();
        
        BigDecimal totalCredits = paymentDTOs.stream()
            .filter(p -> p.getType() == PaymentType.CREDIT)
            .map(PaymentDTO::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalDebits = paymentDTOs.stream()
            .filter(p -> p.getType() == PaymentType.DEBIT)
            .map(PaymentDTO::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal balance = totalCredits.subtract(totalDebits);
        
        // Calculate gold balance (sum of grams for GOLD items)
        BigDecimal goldBalance = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
            .map(p -> {
                // For CREDIT, add grams; for DEBIT, subtract grams
                if (p.getType() == PaymentType.CREDIT) {
                    return p.getGrams();
                } else {
                    return p.getGrams().negate();
                }
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // SILVER - Commented out
        // Calculate silver balance (sum of grams for SILVER items)
        // BigDecimal silverBalance = paymentDTOs.stream()
        //     .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
        //     .map(p -> {
        //         // For CREDIT, add grams; for DEBIT, subtract grams
        //         if (p.getType() == PaymentType.CREDIT) {
        //             return p.getGrams();
        //         } else {
        //             return p.getGrams().negate();
        //         }
        //     })
        //     .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate gold transaction count
        long goldCount = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()))
            .count();
        
        // SILVER - Commented out
        // Calculate silver transaction count
        // long silverCount = paymentDTOs.stream()
        //     .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()))
        //     .count();
        
        Map<String, Object> result = new HashMap<>();
        result.put("personId", personId);
        result.put("personName", person.getName());
        result.put("payments", paymentDTOs);
        result.put("creditCount", creditCount);
        result.put("debitCount", debitCount);
        result.put("totalCredits", totalCredits);
        result.put("totalDebits", totalDebits);
        result.put("balance", balance);
        result.put("goldBalance", goldBalance);
        // SILVER - Commented out
        // result.put("silverBalance", silverBalance);
        result.put("goldCount", goldCount);
        // SILVER - Commented out
        // result.put("silverCount", silverCount);
        result.put("fromDate", fromDate);
        result.put("toDate", toDate);
        
        System.out.println("Returning result map with " + paymentDTOs.size() + " payments");
        System.out.println("Result keys: " + result.keySet());
        System.out.println("Payments in result: " + (result.get("payments") != null ? ((List<?>) result.get("payments")).size() : "null"));
        
        return result;
    }
    
    public PaymentSummaryDTO getPaymentSummary(Long personId) {
        System.out.println("getPaymentSummary called for personId: " + personId);
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        System.out.println("Person found: " + person.getName() + " (ID: " + person.getId() + ")");
        
        List<PaymentDTO> payments = getPaymentsByPerson(personId);
        System.out.println("Found " + payments.size() + " payments for person " + personId);
        
        long creditCount = payments.stream()
            .filter(p -> p.getType() == PaymentType.CREDIT)
            .count();
        
        long debitCount = payments.stream()
            .filter(p -> p.getType() == PaymentType.DEBIT)
            .count();
        
        BigDecimal totalCredits = payments.stream()
            .filter(p -> p.getType() == PaymentType.CREDIT)
            .map(PaymentDTO::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalDebits = payments.stream()
            .filter(p -> p.getType() == PaymentType.DEBIT)
            .map(PaymentDTO::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal balance = paymentRepository.calculateTotalBalance(person);
        
        // Calculate gold balance (sum of grams for GOLD items)
        BigDecimal goldBalance = payments.stream()
            .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
            .map(p -> {
                // For CREDIT, add grams; for DEBIT, subtract grams
                if (p.getType() == PaymentType.CREDIT) {
                    return p.getGrams();
                } else {
                    return p.getGrams().negate();
                }
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // SILVER - Commented out
        // Calculate silver balance (sum of grams for SILVER items)
        // BigDecimal silverBalance = payments.stream()
        //     .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
        //     .map(p -> {
        //         // For CREDIT, add grams; for DEBIT, subtract grams
        //         if (p.getType() == PaymentType.CREDIT) {
        //             return p.getGrams();
        //         } else {
        //             return p.getGrams().negate();
        //         }
        //     })
        //     .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate gold transaction count
        long goldCount = payments.stream()
            .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()))
            .count();
        
        // SILVER - Commented out
        // Calculate silver transaction count
        // long silverCount = payments.stream()
        //     .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()))
        //     .count();
        
        PaymentSummaryDTO summary = new PaymentSummaryDTO(
            person.getId(),
            person.getName(),
            payments,
            creditCount,
            debitCount,
            totalCredits,
            totalDebits,
            balance
        );
        summary.setGoldBalance(goldBalance);
        // SILVER - Commented out
        // summary.setSilverBalance(silverBalance);
        summary.setGoldCount(goldCount);
        // SILVER - Commented out
        // summary.setSilverCount(silverCount);
        
        return summary;
    }
    
    private PaymentDTO convertToDTO(Payment payment) {
        PaymentDTO dto = new PaymentDTO();
        dto.setId(payment.getId());
        dto.setPersonId(payment.getPerson().getId());
        dto.setPersonName(payment.getPerson().getName());
        dto.setPhoneNumber(payment.getPerson().getPhoneNumber()); // Add phone number
        dto.setType(payment.getType());
        dto.setAmount(payment.getAmount());
        dto.setFileName(payment.getFileName());
        dto.setTransactionDate(payment.getTransactionDate());
        dto.setBalanceAfter(payment.getBalanceAfter());
        dto.setItemType(payment.getItemType());
        dto.setItemImageName(payment.getItemImageName());
        dto.setGrams(payment.getGrams());
        
        // Convert receipt files to DTOs
        try {
            List<com.ledger.entity.ReceiptFile> receiptFiles = payment.getReceiptFiles();
            if (receiptFiles != null && !receiptFiles.isEmpty()) {
                List<com.ledger.dto.ReceiptFileDTO> receiptFileDTOs = receiptFiles.stream()
                    .filter(rf -> rf != null && rf.getFileName() != null)
                    .map(rf -> new com.ledger.dto.ReceiptFileDTO(rf.getId(), rf.getFileName()))
                    .collect(Collectors.toList());
                dto.setReceiptFiles(receiptFileDTOs);
                System.out.println("Payment ID " + payment.getId() + " has " + receiptFileDTOs.size() + " receipt files");
            } else {
                System.out.println("Payment ID " + payment.getId() + " has no receipt files (null or empty)");
            }
        } catch (Exception e) {
            System.err.println("Error converting receipt files for payment " + payment.getId() + ": " + e.getMessage());
            e.printStackTrace();
        }
        
        return dto;
    }
    
    public byte[] generatePaymentHistoryPDF(Long personId, LocalDate fromDate, LocalDate toDate) throws IOException {
        Map<String, Object> history = getPaymentHistoryByDateRange(personId, fromDate, toDate);
        
        // Generate HTML report that can be printed to PDF
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Payment History</title>");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; margin: 20px; }");
        html.append("h1 { color: #2c3e50; }");
        html.append("table { width: 100%; border-collapse: collapse; margin-top: 20px; }");
        html.append("th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }");
        html.append("th { background-color: #34495e; color: white; }");
        html.append("tr:nth-child(even) { background-color: #f2f2f2; }");
        html.append(".summary { margin: 20px 0; padding: 15px; background-color: #ecf0f1; border-radius: 5px; }");
        html.append(".summary-item { margin: 5px 0; }");
        html.append("@media print { body { margin: 0; } }");
        html.append("</style></head><body>");
        
        String personName = (String) history.get("personName");
        // Total Credits and Total Debits - Commented out (not displayed in PDF)
        // BigDecimal totalCredits = (BigDecimal) history.get("totalCredits");
        // BigDecimal totalDebits = (BigDecimal) history.get("totalDebits");
        BigDecimal balance = (BigDecimal) history.get("balance");
        // Long creditCount = ((Number) history.get("creditCount")).longValue();
        // Long debitCount = ((Number) history.get("debitCount")).longValue();
        BigDecimal goldBalance = (BigDecimal) history.get("goldBalance");
        // SILVER - Commented out
        // BigDecimal silverBalance = (BigDecimal) history.get("silverBalance");
        Long goldCount = ((Number) history.get("goldCount")).longValue();
        // SILVER - Commented out
        // Long silverCount = ((Number) history.get("silverCount")).longValue();
        
        html.append("<h1>Payment History Report</h1>");
        html.append("<div class='summary'>");
        html.append("<div class='summary-item'><strong>Person:</strong> ").append(escapeHtml(personName)).append("</div>");
        html.append("<div class='summary-item'><strong>From Date:</strong> ").append(fromDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append("</div>");
        html.append("<div class='summary-item'><strong>To Date:</strong> ").append(toDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append("</div>");
        // Total Credits and Total Debits - Commented out
        // html.append("<div class='summary-item'><strong>Total Credits:</strong> ₹").append(formatCurrency(totalCredits)).append(" (").append(creditCount).append(" transactions)</div>");
        // html.append("<div class='summary-item'><strong>Total Debits:</strong> ₹").append(formatCurrency(totalDebits)).append(" (").append(debitCount).append(" transactions)</div>");
        html.append("<div class='summary-item'><strong>Balance:</strong> ₹").append(formatCurrency(balance)).append("</div>");
        html.append("<div class='summary-item'><strong>Gold Balance:</strong> ").append(goldBalance != null ? String.format("%.3f", goldBalance) : "0.000").append(" grams (").append(goldCount).append(" transactions)</div>");
        // SILVER - Commented out
        // html.append("<div class='summary-item'><strong>Silver Balance:</strong> ").append(silverBalance != null ? String.format("%.3f", silverBalance) : "0.000").append(" grams (").append(silverCount).append(" transactions)</div>");
        html.append("</div>");
        
        html.append("<table>");
        html.append("<thead><tr>");
        html.append("<th>ID</th>");
        html.append("<th>Date & Time</th>");
        html.append("<th>Payment Type</th>");
        html.append("<th>Amount</th>");
        html.append("<th>Item Type</th>");
        html.append("<th>Grams</th>");
        html.append("<th>File Name</th>");
        html.append("</tr></thead>");
        html.append("<tbody>");
        
        @SuppressWarnings("unchecked")
        List<PaymentDTO> payments = (List<PaymentDTO>) history.get("payments");
        if (payments != null && !payments.isEmpty()) {
            for (PaymentDTO payment : payments) {
                html.append("<tr>");
                html.append("<td>").append(String.format("%06d", payment.getId())).append("</td>");
                html.append("<td>").append(payment.getTransactionDate() != null ? 
                    payment.getTransactionDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")) : "N/A").append("</td>");
                html.append("<td>").append(payment.getType() != null ? escapeHtml(payment.getType().toString()) : "N/A").append("</td>");
                html.append("<td>₹").append(payment.getAmount() != null ? formatCurrency(payment.getAmount()) : "0.00").append("</td>");
                html.append("<td>").append(payment.getItemType() != null ? escapeHtml(payment.getItemType()) : "N/A").append("</td>");
                html.append("<td>").append(payment.getGrams() != null ? String.format("%.3f", payment.getGrams()) + " grams" : "N/A").append("</td>");
                html.append("<td>").append(payment.getFileName() != null ? escapeHtml(payment.getFileName().replace("_", "")) : "N/A").append("</td>");
                html.append("</tr>");
            }
        } else {
            html.append("<tr><td colspan='7' style='text-align: center; padding: 20px;'>No payments found for the selected date range.</td></tr>");
        }
        
        html.append("</tbody></table>");
        html.append("<script>window.onload = function() { window.print(); }</script>");
        html.append("</body></html>");
        
        // Return HTML that can be printed to PDF by browser
        return html.toString().getBytes("UTF-8");
    }
    
    // Helper method to escape HTML
    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
    
    // Helper method to format currency
    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "0.00";
        return String.format("%.2f", amount);
    }
}

