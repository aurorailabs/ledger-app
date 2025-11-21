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

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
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
                                    MultipartFile file, String itemType, MultipartFile itemImage) throws IOException {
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
        
        return new PaymentSummaryDTO(
            person.getId(),
            person.getName(),
            payments,
            creditCount,
            debitCount,
            totalCredits,
            totalDebits,
            balance
        );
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
        return dto;
    }
}

