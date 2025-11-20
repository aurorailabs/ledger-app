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
                                    MultipartFile file) throws IOException {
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
        
        // Create payment
        Payment payment = new Payment(person, type, amount, fileName, filePath, fileContentType);
        
        // Calculate balance after this transaction
        BigDecimal currentBalance = paymentRepository.calculateTotalBalance(person);
        BigDecimal newBalance = type == PaymentType.CREDIT 
            ? currentBalance.add(amount) 
            : currentBalance.subtract(amount);
        payment.setBalanceAfter(newBalance);
        
        Payment savedPayment = paymentRepository.save(payment);
        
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
        return dto;
    }
}

