package com.ledger.service;

import com.ledger.dto.PaymentDTO;
import com.ledger.dto.PaymentSummaryDTO;
import com.ledger.entity.Payment;
import com.ledger.entity.PaymentType;
import com.ledger.entity.Person;
import com.ledger.repository.PaymentRepository;
import com.ledger.repository.PersonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private PersonRepository personRepository;
    
    @Autowired
    private com.ledger.repository.ReceiptFileRepository receiptFileRepository;
    
    @Value("${file.upload-dir}")
    private String uploadDir;
    
    public PaymentDTO createPayment(Long personId, PaymentType type, BigDecimal amount, 
                                    String itemType, BigDecimal grams, String receiptNumber, LocalDate paymentDate, String note1, String note2, String status, List<MultipartFile> receiptFiles) throws IOException {
        logger.debug("Creating payment for personId: {}, type: {}, amount: {}, itemType: {}, receiptFiles count: {}", 
            personId, type, amount, itemType, receiptFiles != null ? receiptFiles.size() : 0);
        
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
        
        // Set grams if provided (for GOLD)
        if (grams != null && grams.compareTo(BigDecimal.ZERO) > 0) {
            payment.setGrams(grams);
        }
        
        // Set receipt number if provided
        if (receiptNumber != null && !receiptNumber.trim().isEmpty()) {
            payment.setReceiptNumber(receiptNumber.trim().toUpperCase());
        }
        
        // Set payment date if provided
        if (paymentDate != null) {
            payment.setPaymentDate(paymentDate);
        }
        
        // Set Note 1 if provided
        if (note1 != null && !note1.trim().isEmpty()) {
            payment.setNote1(note1.trim());
        }
        
        // Set Note 2 if provided
        if (note2 != null && !note2.trim().isEmpty()) {
            payment.setNote2(note2.trim());
        }
        
        // Set status if provided
        if (status != null && !status.trim().isEmpty()) {
            payment.setStatus(status.trim().toUpperCase());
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
            logger.debug("Saved {} receipt files for payment ID {}", savedReceiptFiles.size(), savedPayment.getId());
        }
        
        return convertToDTO(savedPayment);
    }
    
    public PaymentDTO updatePayment(Long paymentId, Long personId, PaymentType type, BigDecimal amount, 
                                    String itemType, BigDecimal grams, String receiptNumber, LocalDate paymentDate, 
                                    String note1, String note2, String status, List<MultipartFile> receiptFiles, 
                                    List<Long> receiptFileIdsToDelete) throws IOException {
        logger.debug("Updating payment ID: {}", paymentId);
        
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new RuntimeException("Payment not found with id: " + paymentId));
        
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        // Initialize receiptFiles list to ensure it's loaded
        try {
            List<com.ledger.entity.ReceiptFile> existingReceiptFiles = payment.getReceiptFiles();
            if (existingReceiptFiles != null) {
                existingReceiptFiles.size(); // Force initialization of lazy-loaded collection
                logger.debug("Payment ID {} has {} receipt files before update", paymentId, existingReceiptFiles.size());
            }
        } catch (Exception e) {
            logger.warn("Could not initialize receiptFiles for payment ID {}: {}", paymentId, e.getMessage());
        }
        
        // Update payment fields
        payment.setPerson(person);
        payment.setType(type);
        payment.setAmount(amount);
        
        if (itemType == null || itemType.trim().isEmpty()) {
            throw new RuntimeException("Item Type is required but was null or empty");
        }
        payment.setItemType(itemType.trim());
        
        if (grams != null && grams.compareTo(BigDecimal.ZERO) > 0) {
            payment.setGrams(grams);
        } else {
            payment.setGrams(null);
        }
        
        if (receiptNumber != null && !receiptNumber.trim().isEmpty()) {
            payment.setReceiptNumber(receiptNumber.trim().toUpperCase());
        } else {
            payment.setReceiptNumber(null);
        }
        
        if (paymentDate != null) {
            payment.setPaymentDate(paymentDate);
        } else {
            payment.setPaymentDate(null);
        }
        
        if (note1 != null && !note1.trim().isEmpty()) {
            payment.setNote1(note1.trim());
        } else {
            payment.setNote1(null);
        }
        
        if (note2 != null && !note2.trim().isEmpty()) {
            payment.setNote2(note2.trim());
        } else {
            payment.setNote2(null);
        }
        
        if (status != null && !status.trim().isEmpty()) {
            payment.setStatus(status.trim().toUpperCase());
        } else {
            payment.setStatus(null);
        }
        
        // Recalculate balance after this transaction
        BigDecimal currentBalance = paymentRepository.calculateTotalBalance(person);
        BigDecimal newBalance = type == PaymentType.CREDIT 
            ? currentBalance.add(amount) 
            : currentBalance.subtract(amount);
        payment.setBalanceAfter(newBalance);
        
        // Delete receipt files if IDs are provided (do this BEFORE saving payment to avoid stale references)
        if (receiptFileIdsToDelete != null && !receiptFileIdsToDelete.isEmpty()) {
            logger.debug("Deleting {} receipt files for payment ID {}", receiptFileIdsToDelete.size(), paymentId);
            for (Long receiptFileId : receiptFileIdsToDelete) {
                try {
                    com.ledger.entity.ReceiptFile receiptFile = receiptFileRepository.findById(receiptFileId)
                        .orElse(null);
                    if (receiptFile != null) {
                        // Verify the receipt file belongs to this payment
                        Long filePaymentId = receiptFile.getPayment() != null ? receiptFile.getPayment().getId() : null;
                        if (filePaymentId != null && filePaymentId.equals(paymentId)) {
                            // Remove from payment's receiptFiles list if loaded
                            List<com.ledger.entity.ReceiptFile> paymentReceiptFiles = payment.getReceiptFiles();
                            if (paymentReceiptFiles != null) {
                                paymentReceiptFiles.removeIf(rf -> rf.getId() != null && rf.getId().equals(receiptFileId));
                            }
                            
                            // Delete the physical file
                            if (receiptFile.getFilePath() != null) {
                                try {
                                    Path filePath = Paths.get(receiptFile.getFilePath());
                                    if (Files.exists(filePath)) {
                                        Files.delete(filePath);
                                        logger.debug("Deleted receipt file from filesystem: {}", receiptFile.getFilePath());
                                    }
                                } catch (IOException e) {
                                    logger.warn("Failed to delete receipt file from filesystem: {}, error: {}", receiptFile.getFilePath(), e.getMessage());
                                }
                            }
                            
                            // Delete from database
                            receiptFileRepository.delete(receiptFile);
                            logger.info("Deleted receipt file entity with ID: {} for payment ID: {}", receiptFileId, paymentId);
                        } else {
                            logger.warn("Receipt file ID {} does not belong to payment ID {}, skipping deletion", receiptFileId, paymentId);
                        }
                    } else {
                        logger.warn("Receipt file with ID {} not found, skipping deletion", receiptFileId);
                    }
                } catch (Exception e) {
                    logger.error("Error deleting receipt file with ID {}: {}", receiptFileId, e.getMessage(), e);
                }
            }
            // Flush after all deletions to ensure they're committed
            receiptFileRepository.flush();
            logger.info("Successfully processed deletion of {} receipt file(s) for payment ID {}", receiptFileIdsToDelete.size(), paymentId);
        }
        
        // Save updated payment (after deleting receipt files)
        Payment savedPayment = paymentRepository.save(payment);
        
        // Handle receipt files if provided (add new ones, existing ones remain)
        if (receiptFiles != null && !receiptFiles.isEmpty()) {
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            List<com.ledger.entity.ReceiptFile> newReceiptFiles = new ArrayList<>();
            
            for (MultipartFile receiptFile : receiptFiles) {
                if (receiptFile != null && !receiptFile.isEmpty()) {
                    String fileName = receiptFile.getOriginalFilename();
                    String fileContentType = receiptFile.getContentType();
                    
                    String uniqueFileName = UUID.randomUUID().toString() + "_" + fileName;
                    String filePath = uploadPath.resolve(uniqueFileName).toString();
                    
                    Files.copy(receiptFile.getInputStream(), Paths.get(filePath));
                    
                    com.ledger.entity.ReceiptFile receiptFileEntity = new com.ledger.entity.ReceiptFile(
                        savedPayment, fileName, filePath, fileContentType
                    );
                    newReceiptFiles.add(receiptFileRepository.save(receiptFileEntity));
                }
            }
            
            if (!newReceiptFiles.isEmpty()) {
                List<com.ledger.entity.ReceiptFile> existingFiles = savedPayment.getReceiptFiles();
                if (existingFiles == null) {
                    existingFiles = new ArrayList<>();
                }
                existingFiles.addAll(newReceiptFiles);
                savedPayment.setReceiptFiles(existingFiles);
                logger.debug("Added {} new receipt files to payment ID {}", newReceiptFiles.size(), paymentId);
            }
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
                        logger.debug("Payment ID {} receiptFiles initialized, count: {}", payment.getId(), receiptFiles.size());
                    }
                } catch (Exception e) {
                    logger.error("Error initializing receiptFiles for payment {}: {}", payment.getId(), e.getMessage());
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
        return getPaymentHistoryByDateRange(personId, fromDate, toDate, null);
    }
    
    public Map<String, Object> getPaymentHistoryByDateRange(Long personId, LocalDate fromDate, LocalDate toDate, String status) {
        logger.debug("getPaymentHistoryByDateRange called: personId={}, fromDate={}, toDate={}, status={}", personId, fromDate, toDate, status);
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate.atTime(LocalTime.MAX);
        logger.debug("Date range: fromDateTime={}, toDateTime={}", fromDateTime, toDateTime);
        
        // First check if there are ANY payments for this person (for debugging) - try both methods
        List<Payment> allPersonPayments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
        List<Payment> allPersonPaymentsNative = paymentRepository.findAllByPersonIdNative(personId);
        
        logger.debug("Total payments for person {} (JPQL, without date filter): {}", personId, allPersonPayments.size());
        logger.debug("Total payments for person {} (Native SQL, without date filter): {}", personId, allPersonPaymentsNative.size());
        
        // Use native query result if it finds more
        if (allPersonPaymentsNative.size() > allPersonPayments.size()) {
            logger.warn("Native query found more payments! Using native results. JPQL: {}, Native: {}", allPersonPayments.size(), allPersonPaymentsNative.size());
            allPersonPayments = allPersonPaymentsNative;
        }
        
        // Try both JPQL and native query to see if there's a difference
        List<Payment> payments = paymentRepository.findByPersonAndDateRange(person, fromDateTime, toDateTime);
        logger.debug("Found {} payments using JPQL query", payments.size());
        
        // Also try native query to verify
        List<Payment> paymentsNative = paymentRepository.findByPersonAndDateRangeNative(personId, fromDateTime, toDateTime);
        logger.debug("Found {} payments using native SQL query", paymentsNative.size());
        
        // Use native query result if JPQL returns empty but native doesn't
        if (payments.isEmpty() && !paymentsNative.isEmpty()) {
            logger.warn("JPQL returned empty but native query found payments! Using native query results.");
            payments = paymentsNative;
        } else if (!payments.isEmpty() && paymentsNative.isEmpty()) {
            logger.warn("Native query returned empty but JPQL found payments!");
        } else if (payments.size() != paymentsNative.size()) {
            logger.warn("Query result mismatch! JPQL: {}, Native: {}", payments.size(), paymentsNative.size());
            // Use the one with more results
            if (paymentsNative.size() > payments.size()) {
                payments = paymentsNative;
            }
        }
        
        // If still no payments found, try without date filter as a last resort
        if (payments.isEmpty() && allPersonPayments.size() > 0) {
            logger.warn("No payments in date range, but {} payments exist. Showing all payments.", allPersonPayments.size());
            payments = allPersonPayments;
        }
        
        logger.debug("Final payment count (before status filter): {}", payments.size());
        
        // Filter by status if provided
        if (status != null && !status.trim().isEmpty()) {
            final String statusFilter = status.trim().toUpperCase();
            logger.debug("Applying status filter: {}", statusFilter);
            
            int beforeFilterCount = payments.size();
            payments = payments.stream()
                .filter(p -> {
                    String paymentStatus = p.getStatus();
                    if (paymentStatus == null || paymentStatus.trim().isEmpty()) {
                        return false;
                    }
                    String normalizedStatus = paymentStatus.trim().toUpperCase();
                    return normalizedStatus.equals(statusFilter);
                })
                .collect(Collectors.toList());
            
            logger.debug("Payment count after status filter ({}): {} (was {})", statusFilter, payments.size(), beforeFilterCount);
        }
        
        List<PaymentDTO> paymentDTOs = payments.stream()
            .map(payment -> {
                // Initialize receiptFiles if lazy loaded
                try {
                    if (payment.getReceiptFiles() != null) {
                        payment.getReceiptFiles().size(); // Force initialization
                    }
                } catch (Exception e) {
                    logger.error("Error initializing receiptFiles for payment {}: {}", payment.getId(), e.getMessage());
                }
                return convertToDTO(payment);
            })
            .collect(Collectors.toList());
        
        logger.debug("Converted {} payments to DTOs", paymentDTOs.size());
        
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
        
        logger.debug("Returning result map with {} payments. Result keys: {}", paymentDTOs.size(), result.keySet());
        
        return result;
    }
    
    // Get payment history for all persons by date range
    public Map<String, Object> getAllPaymentsHistoryByDateRange(LocalDate fromDate, LocalDate toDate, String status) {
        logger.debug("getAllPaymentsHistoryByDateRange called: fromDate={}, toDate={}, status={}", fromDate, toDate, status);
        
        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate.atTime(LocalTime.MAX);
        logger.debug("Date range: fromDateTime={}, toDateTime={}", fromDateTime, toDateTime);
        
        // Get payments by date range (all persons)
        List<Payment> payments = paymentRepository.findByDateRange(fromDateTime, toDateTime);
        logger.debug("Found {} payments using JPQL query (all persons)", payments.size());
        
        // Also try native query to verify
        List<Payment> paymentsNative = paymentRepository.findByDateRangeNative(fromDateTime, toDateTime);
        logger.debug("Found {} payments using native SQL query (all persons)", paymentsNative.size());
        
        // Use native query result if JPQL returns empty but native doesn't
        if (payments.isEmpty() && !paymentsNative.isEmpty()) {
            logger.warn("JPQL returned empty but native query found payments! Using native query results.");
            payments = paymentsNative;
        } else if (payments.size() != paymentsNative.size()) {
            logger.warn("Query result mismatch! JPQL: {}, Native: {}", payments.size(), paymentsNative.size());
            // Use the one with more results
            if (paymentsNative.size() > payments.size()) {
                payments = paymentsNative;
            }
        }
        
        logger.debug("Final payment count (before status filter): {}", payments.size());
        
        // Filter by status if provided
        if (status != null && !status.trim().isEmpty()) {
            final String statusFilter = status.trim().toUpperCase();
            logger.debug("Applying status filter: {}", statusFilter);
            
            int beforeFilterCount = payments.size();
            payments = payments.stream()
                .filter(p -> {
                    String paymentStatus = p.getStatus();
                    if (paymentStatus == null || paymentStatus.trim().isEmpty()) {
                        return false;
                    }
                    String normalizedStatus = paymentStatus.trim().toUpperCase();
                    return normalizedStatus.equals(statusFilter);
                })
                .collect(Collectors.toList());
            
            logger.debug("Payment count after status filter ({}): {} (was {})", statusFilter, payments.size(), beforeFilterCount);
        }
        
        List<PaymentDTO> paymentDTOs = payments.stream()
            .map(payment -> {
                // Initialize receiptFiles if lazy loaded
                try {
                    if (payment.getReceiptFiles() != null) {
                        payment.getReceiptFiles().size(); // Force initialization
                    }
                } catch (Exception e) {
                    logger.error("Error initializing receiptFiles for payment {}: {}", payment.getId(), e.getMessage());
                }
                return convertToDTO(payment);
            })
            .collect(Collectors.toList());
        
        logger.debug("Converted {} payments to DTOs", paymentDTOs.size());
        
        // Calculate summary statistics
        BigDecimal totalCredits = paymentDTOs.stream()
            .filter(p -> p.getType() == PaymentType.CREDIT)
            .map(PaymentDTO::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalDebits = paymentDTOs.stream()
            .filter(p -> p.getType() == PaymentType.DEBIT)
            .map(PaymentDTO::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal balance = totalCredits.subtract(totalDebits);
        
        // Calculate gold balance
        BigDecimal goldBalance = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && p.getItemType().equalsIgnoreCase("GOLD") && p.getGrams() != null)
            .map(p -> {
                if (p.getType() == PaymentType.CREDIT) {
                    return p.getGrams();
                } else {
                    return p.getGrams().negate();
                }
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        long goldCount = paymentDTOs.stream()
            .filter(p -> p.getItemType() != null && p.getItemType().equalsIgnoreCase("GOLD") && p.getGrams() != null)
            .count();
        
        Map<String, Object> result = new HashMap<>();
        result.put("payments", paymentDTOs);
        result.put("personName", "All Persons");
        result.put("totalCredits", totalCredits);
        result.put("totalDebits", totalDebits);
        result.put("balance", balance);
        result.put("goldBalance", goldBalance);
        result.put("goldCount", goldCount);
        result.put("fromDate", fromDate);
        result.put("toDate", toDate);
        
        logger.debug("Returning result map with {} payments (all persons)", paymentDTOs.size());
        return result;
    }
    
    public PaymentSummaryDTO getPaymentSummary(Long personId) {
        logger.debug("getPaymentSummary called for personId: {}", personId);
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        logger.debug("Person found: {} (ID: {})", person.getName(), person.getId());
        
        List<PaymentDTO> payments = getPaymentsByPerson(personId);
        logger.debug("Found {} payments for person {}", payments.size(), personId);
        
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
        dto.setReceiptNumber(payment.getReceiptNumber());
        dto.setPaymentDate(payment.getPaymentDate());
        dto.setNote1(payment.getNote1());
        dto.setNote2(payment.getNote2());
        dto.setStatus(payment.getStatus());
        
        // Convert receipt files to DTOs
        try {
            List<com.ledger.entity.ReceiptFile> receiptFiles = payment.getReceiptFiles();
            if (receiptFiles != null && !receiptFiles.isEmpty()) {
                List<com.ledger.dto.ReceiptFileDTO> receiptFileDTOs = receiptFiles.stream()
                    .filter(rf -> rf != null && rf.getFileName() != null)
                    .map(rf -> new com.ledger.dto.ReceiptFileDTO(rf.getId(), rf.getFileName()))
                    .collect(Collectors.toList());
                dto.setReceiptFiles(receiptFileDTOs);
                logger.debug("Payment ID {} has {} receipt files", payment.getId(), receiptFileDTOs.size());
            }
        } catch (Exception e) {
            logger.error("Error converting receipt files for payment {}: {}", payment.getId(), e.getMessage(), e);
        }
        
        return dto;
    }
    
    public byte[] generatePaymentHistoryPDF(Long personId, LocalDate fromDate, LocalDate toDate) throws IOException {
        return generatePaymentHistoryPDF(personId, fromDate, toDate, null);
    }
    
    public byte[] generateAllPaymentsHistoryPDF(LocalDate fromDate, LocalDate toDate, String status) throws IOException {
        Map<String, Object> history = getAllPaymentsHistoryByDateRange(fromDate, toDate, status);
        
        // Generate HTML report that can be printed to PDF
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Payment History - All Persons</title>");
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
        BigDecimal balance = (BigDecimal) history.get("balance");
        BigDecimal goldBalance = (BigDecimal) history.get("goldBalance");
        Long goldCount = ((Number) history.get("goldCount")).longValue();
        
        html.append("<h1>Payment History Report - All Persons</h1>");
        html.append("<div class='summary'>");
        html.append("<div class='summary-item'><strong>Person:</strong> ").append(escapeHtml(personName)).append("</div>");
        html.append("<div class='summary-item'><strong>From Date:</strong> ").append(fromDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append("</div>");
        html.append("<div class='summary-item'><strong>To Date:</strong> ").append(toDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append("</div>");
        if (status != null && !status.trim().isEmpty()) {
            html.append("<div class='summary-item'><strong>Status Filter:</strong> ").append(escapeHtml(status)).append("</div>");
        }
        html.append("<div class='summary-item'><strong>Balance:</strong> ₹").append(formatCurrency(balance)).append("</div>");
        html.append("<div class='summary-item'><strong>Gold Balance:</strong> ").append(goldBalance != null ? String.format("%.3f", goldBalance) : "0.000").append(" grams (").append(goldCount).append(" transactions)</div>");
        html.append("</div>");
        
        html.append("<table>");
        html.append("<thead><tr>");
        html.append("<th>ID</th>");
        html.append("<th>Name</th>");
        html.append("<th>Phone Number</th>");
        html.append("<th>Initiated time</th>");
        html.append("<th>Payment Date</th>");
        html.append("<th style='text-align: center;'>Receipt #</th>");
        html.append("<th style='text-align: right;'>Debit Amount</th>");
        html.append("<th style='text-align: right;'>Credit Amount</th>");
        html.append("<th style='text-align: right;'>Gold (grams)</th>");
        html.append("<th style='text-align: center;'>Status</th>");
        html.append("<th>Note 1</th>");
        html.append("<th>Receipt Files</th>");
        html.append("</tr></thead>");
        html.append("<tbody>");
        
        @SuppressWarnings("unchecked")
        List<PaymentDTO> payments = (List<PaymentDTO>) history.get("payments");
        if (payments != null && !payments.isEmpty()) {
            for (PaymentDTO payment : payments) {
                html.append("<tr>");
                html.append("<td>").append(String.format("%06d", payment.getId())).append("</td>");
                html.append("<td>").append(payment.getPersonName() != null ? escapeHtml(payment.getPersonName()) : "N/A").append("</td>");
                html.append("<td>").append(payment.getPhoneNumber() != null ? escapeHtml(payment.getPhoneNumber()) : "N/A").append("</td>");
                html.append("<td>").append(payment.getTransactionDate() != null ? 
                    payment.getTransactionDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy, HH:mm")) : "N/A").append("</td>");
                
                // Payment Date
                String paymentDateStr = "-";
                if (payment.getPaymentDate() != null) {
                    paymentDateStr = payment.getPaymentDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
                }
                html.append("<td>").append(paymentDateStr).append("</td>");
                
                // Receipt Number
                String receiptNumber = payment.getReceiptNumber() != null && !payment.getReceiptNumber().trim().isEmpty() ? escapeHtml(payment.getReceiptNumber()) : "-";
                html.append("<td style='text-align: center;'>").append(receiptNumber).append("</td>");
                
                // Debit and Credit Amounts
                String debitAmount = "-";
                String creditAmount = "-";
                if (payment.getType() != null && payment.getAmount() != null) {
                    if (payment.getType() == PaymentType.DEBIT) {
                        debitAmount = "₹" + formatCurrency(payment.getAmount());
                    } else if (payment.getType() == PaymentType.CREDIT) {
                        creditAmount = "₹" + formatCurrency(payment.getAmount());
                    }
                }
                html.append("<td style='text-align: right;'>").append(debitAmount).append("</td>");
                html.append("<td style='text-align: right;'>").append(creditAmount).append("</td>");
                
                // Gold grams
                String goldGrams = "0.000";
                if (payment.getItemType() != null && payment.getItemType().equalsIgnoreCase("GOLD") && payment.getGrams() != null) {
                    goldGrams = String.format("%.3f", payment.getGrams());
                }
                html.append("<td style='text-align: right;'>").append(goldGrams).append("</td>");
                
                // Status
                String statusStr = payment.getStatus() != null && !payment.getStatus().trim().isEmpty() ? escapeHtml(payment.getStatus()) : "-";
                html.append("<td style='text-align: center;'>").append(statusStr).append("</td>");
                
                // Note 1
                String note1 = payment.getNote1() != null && !payment.getNote1().trim().isEmpty() ? escapeHtml(payment.getNote1()) : "-";
                html.append("<td>").append(note1).append("</td>");
                
                // Receipt Files (just file names, comma-separated)
                String receiptFilesStr = "-";
                if (payment.getReceiptFiles() != null && !payment.getReceiptFiles().isEmpty()) {
                    List<String> fileNames = payment.getReceiptFiles().stream()
                        .filter(rf -> rf != null && rf.getFileName() != null && !rf.getFileName().trim().isEmpty())
                        .map(rf -> escapeHtml(rf.getFileName()))
                        .collect(Collectors.toList());
                    if (!fileNames.isEmpty()) {
                        receiptFilesStr = String.join(", ", fileNames);
                    }
                } else if (payment.getFileName() != null && !payment.getFileName().trim().isEmpty()) {
                    // Fallback to old single file if receiptFiles not available
                    receiptFilesStr = escapeHtml(payment.getFileName());
                }
                html.append("<td>").append(receiptFilesStr).append("</td>");
                
                html.append("</tr>");
            }
        } else {
            html.append("<tr><td colspan='13' style='text-align: center; padding: 20px;'>No payments found for the selected date range.</td></tr>");
        }
        
        html.append("</tbody></table>");
        html.append("<script>window.onload = function() { window.print(); }</script>");
        html.append("</body></html>");
        
        // Return HTML that can be printed to PDF by browser
        return html.toString().getBytes("UTF-8");
    }
    
    public byte[] generatePaymentHistoryPDF(Long personId, LocalDate fromDate, LocalDate toDate, String status) throws IOException {
        Map<String, Object> history = getPaymentHistoryByDateRange(personId, fromDate, toDate, status);
        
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
        if (status != null && !status.trim().isEmpty()) {
            html.append("<div class='summary-item'><strong>Status Filter:</strong> ").append(escapeHtml(status)).append("</div>");
        }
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
        html.append("<th>Name</th>");
        html.append("<th>Phone Number</th>");
        html.append("<th>Initiated time</th>");
        html.append("<th>Payment Date</th>");
        html.append("<th style='text-align: center;'>Receipt #</th>");
        html.append("<th style='text-align: right;'>Debit Amount</th>");
        html.append("<th style='text-align: right;'>Credit Amount</th>");
        html.append("<th style='text-align: right;'>Gold (grams)</th>");
        html.append("<th style='text-align: center;'>Gold Type</th>");
        html.append("<th style='text-align: center;'>Status</th>");
        html.append("<th>Note 1</th>");
        html.append("<th>Receipt Files</th>");
        html.append("</tr></thead>");
        html.append("<tbody>");
        
        @SuppressWarnings("unchecked")
        List<PaymentDTO> payments = (List<PaymentDTO>) history.get("payments");
        if (payments != null && !payments.isEmpty()) {
            for (PaymentDTO payment : payments) {
                html.append("<tr>");
                html.append("<td>").append(String.format("%06d", payment.getId())).append("</td>");
                html.append("<td>").append(payment.getPersonName() != null ? escapeHtml(payment.getPersonName()) : "N/A").append("</td>");
                html.append("<td>").append(payment.getPhoneNumber() != null ? escapeHtml(payment.getPhoneNumber()) : "N/A").append("</td>");
                html.append("<td>").append(payment.getTransactionDate() != null ? 
                    payment.getTransactionDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy, HH:mm")) : "N/A").append("</td>");
                
                // Payment Date
                String paymentDateStr = "-";
                if (payment.getPaymentDate() != null) {
                    paymentDateStr = payment.getPaymentDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
                }
                html.append("<td>").append(paymentDateStr).append("</td>");
                
                // Receipt Number
                String receiptNumber = payment.getReceiptNumber() != null && !payment.getReceiptNumber().trim().isEmpty() ? escapeHtml(payment.getReceiptNumber()) : "-";
                html.append("<td style='text-align: center;'>").append(receiptNumber).append("</td>");
                
                // Debit and Credit Amounts
                String debitAmount = "-";
                String creditAmount = "-";
                if (payment.getType() != null && payment.getAmount() != null) {
                    if (payment.getType() == PaymentType.DEBIT) {
                        debitAmount = "₹" + formatCurrency(payment.getAmount());
                    } else if (payment.getType() == PaymentType.CREDIT) {
                        creditAmount = "₹" + formatCurrency(payment.getAmount());
                    }
                }
                html.append("<td style='text-align: right;'>").append(debitAmount).append("</td>");
                html.append("<td style='text-align: right;'>").append(creditAmount).append("</td>");
                
                // Gold grams
                String goldGrams = "0.000";
                if (payment.getItemType() != null && payment.getItemType().equalsIgnoreCase("GOLD") && payment.getGrams() != null) {
                    goldGrams = String.format("%.3f", payment.getGrams());
                }
                html.append("<td style='text-align: right;'>").append(goldGrams).append("</td>");
                
                // Gold Type - show CREDIT/DEBIT only for GOLD items
                String goldPaymentType = "-";
                if (payment.getItemType() != null && payment.getItemType().equalsIgnoreCase("GOLD") && payment.getType() != null) {
                    goldPaymentType = payment.getType() == PaymentType.CREDIT ? "CREDIT" : 
                                     (payment.getType() == PaymentType.DEBIT ? "DEBIT" : "-");
                }
                html.append("<td style='text-align: center;'>").append(goldPaymentType).append("</td>");
                
                // Status
                String statusStr = payment.getStatus() != null && !payment.getStatus().trim().isEmpty() ? escapeHtml(payment.getStatus()) : "-";
                html.append("<td style='text-align: center;'>").append(statusStr).append("</td>");
                
                // Note 1
                String note1 = payment.getNote1() != null && !payment.getNote1().trim().isEmpty() ? escapeHtml(payment.getNote1()) : "-";
                html.append("<td>").append(note1).append("</td>");
                
                // Receipt Files (just file names, comma-separated)
                String receiptFilesStr = "-";
                if (payment.getReceiptFiles() != null && !payment.getReceiptFiles().isEmpty()) {
                    List<String> fileNames = payment.getReceiptFiles().stream()
                        .filter(rf -> rf != null && rf.getFileName() != null && !rf.getFileName().trim().isEmpty())
                        .map(rf -> escapeHtml(rf.getFileName()))
                        .collect(Collectors.toList());
                    if (!fileNames.isEmpty()) {
                        receiptFilesStr = String.join(", ", fileNames);
                    }
                } else if (payment.getFileName() != null && !payment.getFileName().trim().isEmpty()) {
                    // Fallback to old single file if receiptFiles not available
                    receiptFilesStr = escapeHtml(payment.getFileName());
                }
                html.append("<td>").append(receiptFilesStr).append("</td>");
                
                html.append("</tr>");
            }
        } else {
            html.append("<tr><td colspan='13' style='text-align: center; padding: 20px;'>No payments found for the selected date range.</td></tr>");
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

