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
    
    @Value("${file.upload-dir}")
    private String uploadDir;
    
    public PaymentDTO createPayment(Long personId, PaymentType type, BigDecimal amount, 
                                    MultipartFile file, String itemType, MultipartFile itemImage, BigDecimal grams) throws IOException {
        System.out.println("=== Payment Service Debug ===");
        System.out.println("Service received itemType: '" + itemType + "'");
        System.out.println("Service received itemImage: " + (itemImage != null ? itemImage.getOriginalFilename() : "null"));
        
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        // Save file
        String fileName = null;
        String filePath = null;
        String fileContentType = null;
        
        if (file != null && !file.isEmpty()) {
            fileName = file.getOriginalFilename();
            fileContentType = file.getContentType();
            
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // Generate unique filename
            String uniqueFileName = UUID.randomUUID().toString() + "_" + fileName;
            filePath = uploadPath.resolve(uniqueFileName).toString();
            
            // Save file
            Files.copy(file.getInputStream(), Paths.get(filePath));
        }
        
        // Save item image
        String itemImageName = null;
        String itemImagePath = null;
        String itemImageContentType = null;
        
        if (itemImage != null && !itemImage.isEmpty()) {
            itemImageName = itemImage.getOriginalFilename();
            itemImageContentType = itemImage.getContentType();
            
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // Generate unique filename for item image
            String uniqueItemImageName = UUID.randomUUID().toString() + "_" + itemImageName;
            itemImagePath = uploadPath.resolve(uniqueItemImageName).toString();
            
            // Save item image
            Files.copy(itemImage.getInputStream(), Paths.get(itemImagePath));
        }
        
        // Create payment
        Payment payment = new Payment(person, type, amount, fileName, filePath, fileContentType);
        
        // Set itemType (required field, so it should always have a value)
        if (itemType == null || itemType.trim().isEmpty()) {
            throw new RuntimeException("Item Type is required but was null or empty");
        }
        payment.setItemType(itemType.trim());
        System.out.println("✓ Setting itemType to: '" + itemType.trim() + "'");
        
        // Set item image fields - these will be null if no image was uploaded
        payment.setItemImageName(itemImageName);
        payment.setItemImagePath(itemImagePath);
        payment.setItemImageContentType(itemImageContentType);
        
        System.out.println("✓ Setting itemImageName: " + (itemImageName != null ? "'" + itemImageName + "'" : "null"));
        System.out.println("✓ Setting itemImagePath: " + (itemImagePath != null ? "'" + itemImagePath + "'" : "null"));
        System.out.println("✓ Setting itemImageContentType: " + (itemImageContentType != null ? "'" + itemImageContentType + "'" : "null"));
        
        // Set grams if provided (for GOLD or SILVER)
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
        
        // Debug: Log what will be saved
        System.out.println("=== Before Saving Payment ===");
        System.out.println("Payment itemType: " + (payment.getItemType() != null ? "'" + payment.getItemType() + "'" : "null"));
        System.out.println("Payment itemImageName: " + (payment.getItemImageName() != null ? "'" + payment.getItemImageName() + "'" : "null"));
        System.out.println("Payment itemImagePath: " + (payment.getItemImagePath() != null ? "'" + payment.getItemImagePath() + "'" : "null"));
        
        Payment savedPayment = paymentRepository.save(payment);
        
        // Debug: Log what was saved
        System.out.println("=== After Saving Payment ===");
        System.out.println("Saved Payment ID: " + savedPayment.getId());
        System.out.println("Saved Payment itemType: " + (savedPayment.getItemType() != null ? "'" + savedPayment.getItemType() + "'" : "null"));
        System.out.println("Saved Payment itemImageName: " + (savedPayment.getItemImageName() != null ? "'" + savedPayment.getItemImageName() + "'" : "null"));
        
        return convertToDTO(savedPayment);
    }
    
    public List<PaymentDTO> getPaymentsByPerson(Long personId) {
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        return paymentRepository.findByPersonOrderByTransactionDateDesc(person).stream()
            .map(this::convertToDTO)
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
    
    public Map<String, Object> getPaymentHistoryByDateRange(Long personId, LocalDate fromDate, LocalDate toDate) {
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate.atTime(LocalTime.MAX);
        
        List<Payment> payments = paymentRepository.findByPersonAndDateRange(person, fromDateTime, toDateTime);
        List<PaymentDTO> paymentDTOs = payments.stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
        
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
        
        // Calculate silver balance (sum of grams for SILVER items)
        BigDecimal silverBalance = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
            .map(p -> {
                // For CREDIT, add grams; for DEBIT, subtract grams
                if (p.getType() == PaymentType.CREDIT) {
                    return p.getGrams();
                } else {
                    return p.getGrams().negate();
                }
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate gold transaction count
        long goldCount = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()))
            .count();
        
        // Calculate silver transaction count
        long silverCount = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()))
            .count();
        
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
        result.put("silverBalance", silverBalance);
        result.put("goldCount", goldCount);
        result.put("silverCount", silverCount);
        result.put("fromDate", fromDate);
        result.put("toDate", toDate);
        
        return result;
    }
    
    public PaymentSummaryDTO getPaymentSummary(Long personId) {
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        List<PaymentDTO> payments = getPaymentsByPerson(personId);
        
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
        
        // Calculate silver balance (sum of grams for SILVER items)
        BigDecimal silverBalance = payments.stream()
            .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
            .map(p -> {
                // For CREDIT, add grams; for DEBIT, subtract grams
                if (p.getType() == PaymentType.CREDIT) {
                    return p.getGrams();
                } else {
                    return p.getGrams().negate();
                }
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate gold transaction count
        long goldCount = payments.stream()
            .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()))
            .count();
        
        // Calculate silver transaction count
        long silverCount = payments.stream()
            .filter(p -> p.getItemType() != null && "SILVER".equalsIgnoreCase(p.getItemType()))
            .count();
        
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
        summary.setSilverBalance(silverBalance);
        summary.setGoldCount(goldCount);
        summary.setSilverCount(silverCount);
        
        return summary;
    }
    
    private PaymentDTO convertToDTO(Payment payment) {
        PaymentDTO dto = new PaymentDTO();
        dto.setId(payment.getId());
        dto.setPersonId(payment.getPerson().getId());
        dto.setPersonName(payment.getPerson().getName());
        dto.setType(payment.getType());
        dto.setAmount(payment.getAmount());
        dto.setFileName(payment.getFileName());
        dto.setTransactionDate(payment.getTransactionDate());
        dto.setBalanceAfter(payment.getBalanceAfter());
        dto.setItemType(payment.getItemType());
        dto.setItemImageName(payment.getItemImageName());
        dto.setGrams(payment.getGrams());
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
        BigDecimal totalCredits = (BigDecimal) history.get("totalCredits");
        BigDecimal totalDebits = (BigDecimal) history.get("totalDebits");
        BigDecimal balance = (BigDecimal) history.get("balance");
        Long creditCount = ((Number) history.get("creditCount")).longValue();
        Long debitCount = ((Number) history.get("debitCount")).longValue();
        BigDecimal goldBalance = (BigDecimal) history.get("goldBalance");
        BigDecimal silverBalance = (BigDecimal) history.get("silverBalance");
        Long goldCount = ((Number) history.get("goldCount")).longValue();
        Long silverCount = ((Number) history.get("silverCount")).longValue();
        
        html.append("<h1>Payment History Report</h1>");
        html.append("<div class='summary'>");
        html.append("<div class='summary-item'><strong>Person:</strong> ").append(escapeHtml(personName)).append("</div>");
        html.append("<div class='summary-item'><strong>From Date:</strong> ").append(fromDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append("</div>");
        html.append("<div class='summary-item'><strong>To Date:</strong> ").append(toDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append("</div>");
        html.append("<div class='summary-item'><strong>Total Credits:</strong> ₹").append(formatCurrency(totalCredits)).append(" (").append(creditCount).append(" transactions)</div>");
        html.append("<div class='summary-item'><strong>Total Debits:</strong> ₹").append(formatCurrency(totalDebits)).append(" (").append(debitCount).append(" transactions)</div>");
        html.append("<div class='summary-item'><strong>Balance:</strong> ₹").append(formatCurrency(balance)).append("</div>");
        html.append("<div class='summary-item'><strong>Gold Balance:</strong> ").append(goldBalance != null ? String.format("%.3f", goldBalance) : "0.000").append(" grams (").append(goldCount).append(" transactions)</div>");
        html.append("<div class='summary-item'><strong>Silver Balance:</strong> ").append(silverBalance != null ? String.format("%.3f", silverBalance) : "0.000").append(" grams (").append(silverCount).append(" transactions)</div>");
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

