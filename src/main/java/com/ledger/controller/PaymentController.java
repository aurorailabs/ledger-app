package com.ledger.controller;

import com.ledger.dto.PaymentDTO;
import com.ledger.dto.PaymentSummaryDTO;
import com.ledger.entity.PaymentType;
import com.ledger.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentController.class);
    
    @Autowired
    private PaymentService paymentService;
    
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PaymentDTO> createPayment(
            @RequestParam("personId") Long personId,
            @RequestParam("type") String type,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "itemType", required = false) String itemType,
            @RequestParam(value = "grams", required = false) BigDecimal grams,
            @RequestParam(value = "receiptNumber", required = false) String receiptNumber,
            @RequestParam(value = "paymentDate", required = false) String paymentDate,
            @RequestParam(value = "note1", required = false) String note1,
            @RequestParam(value = "note2", required = false) String note2,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "receiptFiles", required = false) List<MultipartFile> receiptFiles) {
        try {
            logger.debug("Creating payment - itemType: {}", itemType);
            
            // Validate itemType (required field)
            if (itemType == null || itemType.trim().isEmpty()) {
                logger.error("itemType is required but was null or empty");
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Trim and use the itemType value
            String finalItemType = itemType.trim();
            
            // Validate receipt number format if provided
            String finalReceiptNumber = null;
            if (receiptNumber != null && !receiptNumber.trim().isEmpty()) {
                String trimmedReceiptNumber = receiptNumber.trim().toUpperCase();
                // Validate format: 1-3 letters followed by 1-4 numbers, total 1-10 chars
                if (trimmedReceiptNumber.length() < 1 || trimmedReceiptNumber.length() > 10) {
                    logger.error("Receipt number length must be 1 to 10 characters");
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
                if (!trimmedReceiptNumber.matches("^[A-Z]{1,3}[0-9]{1,4}$")) {
                    logger.error("Invalid receipt number format! Expected: 1-3 uppercase letters followed by 1-4 numbers");
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
                finalReceiptNumber = trimmedReceiptNumber;
            }
            
            // Parse payment date if provided (DD-MM-YYYY format)
            LocalDate finalPaymentDate = null;
            if (paymentDate != null && !paymentDate.trim().isEmpty()) {
                try {
                    String trimmedDate = paymentDate.trim();
                    // Parse DD-MM-YYYY format
                    String[] parts = trimmedDate.split("-");
                    if (parts.length == 3) {
                        int day = Integer.parseInt(parts[0]);
                        int month = Integer.parseInt(parts[1]);
                        int year = Integer.parseInt(parts[2]);
                        finalPaymentDate = LocalDate.of(year, month, day);
                    } else {
                        logger.error("Invalid date format! Expected DD-MM-YYYY, got: {}", trimmedDate);
                        return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                    }
                } catch (Exception e) {
                    logger.error("Failed to parse payment date: {}, error: {}", paymentDate, e.getMessage());
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            // Validate Note 1 if provided (allows special characters, max 15 characters)
            String finalNote1 = null;
            if (note1 != null && !note1.trim().isEmpty()) {
                String trimmedNote1 = note1.trim();
                // Convert alphabetic characters to uppercase, preserve all other characters
                trimmedNote1 = trimmedNote1.toUpperCase();
                // Check length
                if (trimmedNote1.length() > 15) {
                    logger.error("Note 1 must not exceed 15 characters");
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
                finalNote1 = trimmedNote1;
            }
            
            // Process Note 2 (convert alphabetic characters to uppercase, preserve all other characters)
            String finalNote2 = null;
            if (note2 != null && !note2.trim().isEmpty()) {
                String trimmedNote2 = note2.trim();
                // Convert only alphabetic characters to uppercase, preserve other characters
                StringBuilder sb = new StringBuilder();
                for (char c : trimmedNote2.toCharArray()) {
                    if (Character.isLowerCase(c)) {
                        sb.append(Character.toUpperCase(c));
                    } else {
                        sb.append(c);
                    }
                }
                finalNote2 = sb.toString();
            }
            
            // Process status (validate it's either OPEN or CLOSED if provided)
            String finalStatus = null;
            if (status != null && !status.trim().isEmpty()) {
                String trimmedStatus = status.trim().toUpperCase();
                if ("OPEN".equals(trimmedStatus) || "CLOSED".equals(trimmedStatus)) {
                    finalStatus = trimmedStatus;
                } else {
                    logger.error("Invalid status! Expected OPEN or CLOSED, got: {}", trimmedStatus);
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            // Validate receipt files count if provided (2-5 files, all optional)
            if (receiptFiles != null && !receiptFiles.isEmpty()) {
                // Filter out empty files
                long nonEmptyCount = receiptFiles.stream().filter(f -> f != null && !f.isEmpty()).count();
                
                // if (nonEmptyCount > 0 && nonEmptyCount < 2) {
                //     return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                // }
                if (nonEmptyCount > 5) {
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            PaymentType paymentType = PaymentType.valueOf(type.toUpperCase());
            PaymentDTO payment = paymentService.createPayment(personId, paymentType, amount, finalItemType, grams, finalReceiptNumber, finalPaymentDate, finalNote1, finalNote2, finalStatus, receiptFiles);
            return new ResponseEntity<>(payment, HttpStatus.CREATED);
        } catch (Exception e) {
            logger.error("Error creating payment: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/person/{personId}")
    public ResponseEntity<List<PaymentDTO>> getPaymentsByPerson(@PathVariable Long personId) {
        try {
            List<PaymentDTO> payments = paymentService.getPaymentsByPerson(personId);
            return new ResponseEntity<>(payments, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PutMapping(value = "/{paymentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PaymentDTO> updatePayment(
            @PathVariable Long paymentId,
            @RequestParam("personId") Long personId,
            @RequestParam("type") String type,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "itemType", required = false) String itemType,
            @RequestParam(value = "grams", required = false) BigDecimal grams,
            @RequestParam(value = "receiptNumber", required = false) String receiptNumber,
            @RequestParam(value = "paymentDate", required = false) String paymentDate,
            @RequestParam(value = "note1", required = false) String note1,
            @RequestParam(value = "note2", required = false) String note2,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "receiptFiles", required = false) List<MultipartFile> receiptFiles,
            @RequestParam(value = "receiptFileIdsToDelete", required = false) List<Long> receiptFileIdsToDelete) {
        try {
            // Validate itemType (required field)
            if (itemType == null || itemType.trim().isEmpty()) {
                logger.error("itemType is required but was null or empty");
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            String finalItemType = itemType.trim();
            
            // Validate receipt number format if provided
            String finalReceiptNumber = null;
            if (receiptNumber != null && !receiptNumber.trim().isEmpty()) {
                String trimmedReceiptNumber = receiptNumber.trim().toUpperCase();
                if (trimmedReceiptNumber.length() < 1 || trimmedReceiptNumber.length() > 10) {
                    logger.error("Receipt number length must be 1 to 10 characters");
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
                if (!trimmedReceiptNumber.matches("^[A-Z]{1,3}[0-9]{1,4}$")) {
                    logger.error("Invalid receipt number format! Expected: 1-3 uppercase letters followed by 1-4 numbers");
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
                finalReceiptNumber = trimmedReceiptNumber;
            }
            
            // Parse payment date if provided (DD-MM-YYYY format)
            LocalDate finalPaymentDate = null;
            if (paymentDate != null && !paymentDate.trim().isEmpty()) {
                try {
                    String trimmedDate = paymentDate.trim();
                    String[] parts = trimmedDate.split("-");
                    if (parts.length == 3) {
                        int day = Integer.parseInt(parts[0]);
                        int month = Integer.parseInt(parts[1]);
                        int year = Integer.parseInt(parts[2]);
                        finalPaymentDate = LocalDate.of(year, month, day);
                    } else {
                        logger.error("Invalid date format! Expected DD-MM-YYYY, got: {}", trimmedDate);
                        return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                    }
                } catch (Exception e) {
                    logger.error("Failed to parse payment date: {}, error: {}", paymentDate, e.getMessage());
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            // Validate Note 1 if provided (allows special characters, max 15 characters)
            String finalNote1 = null;
            if (note1 != null && !note1.trim().isEmpty()) {
                String trimmedNote1 = note1.trim();
                // Convert alphabetic characters to uppercase, preserve all other characters
                trimmedNote1 = trimmedNote1.toUpperCase();
                if (trimmedNote1.length() > 15) {
                    logger.error("Note 1 must not exceed 15 characters");
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
                finalNote1 = trimmedNote1;
            }
            
            // Process Note 2 (convert alphabetic characters to uppercase, preserve all other characters)
            String finalNote2 = null;
            if (note2 != null && !note2.trim().isEmpty()) {
                String trimmedNote2 = note2.trim();
                // Convert only alphabetic characters to uppercase, preserve other characters
                StringBuilder sb = new StringBuilder();
                for (char c : trimmedNote2.toCharArray()) {
                    if (Character.isLowerCase(c)) {
                        sb.append(Character.toUpperCase(c));
                    } else {
                        sb.append(c);
                    }
                }
                finalNote2 = sb.toString();
            }
            
            // Process status
            String finalStatus = null;
            if (status != null && !status.trim().isEmpty()) {
                String trimmedStatus = status.trim().toUpperCase();
                if ("OPEN".equals(trimmedStatus) || "CLOSED".equals(trimmedStatus)) {
                    finalStatus = trimmedStatus;
                } else {
                    logger.error("Invalid status! Expected OPEN or CLOSED, got: {}", trimmedStatus);
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            // Validate receipt files count if provided
            if (receiptFiles != null && !receiptFiles.isEmpty()) {
                long nonEmptyCount = receiptFiles.stream().filter(f -> f != null && !f.isEmpty()).count();
                if (nonEmptyCount > 5) {
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            PaymentType paymentType = PaymentType.valueOf(type.toUpperCase());
            logger.debug("Updating payment ID: {}, receiptFileIdsToDelete: {}", paymentId, receiptFileIdsToDelete);
            PaymentDTO payment = paymentService.updatePayment(paymentId, personId, paymentType, amount, finalItemType, grams, finalReceiptNumber, finalPaymentDate, finalNote1, finalNote2, finalStatus, receiptFiles, receiptFileIdsToDelete);
            return new ResponseEntity<>(payment, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error updating payment: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentDTO> getPayment(@PathVariable Long paymentId) {
        try {
            logger.debug("Getting payment by ID: {}", paymentId);
            PaymentDTO payment = paymentService.getPaymentById(paymentId);
            if (payment == null) {
                logger.warn("Payment not found for ID: {}", paymentId);
                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
            }
            logger.debug("Payment found - ID: {}, Person: {}, Amount: {}", payment.getId(), payment.getPersonName(), payment.getAmount());
            return new ResponseEntity<>(payment, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error getting payment by ID: {}, error: {}", paymentId, e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    
    @GetMapping("/{paymentId}/file")
    public ResponseEntity<byte[]> getFile(@PathVariable Long paymentId) {
        try {
            PaymentDTO payment = paymentService.getPaymentById(paymentId);
            if (payment == null || payment.getFileName() == null) {
                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
            }
            byte[] fileContent = paymentService.getFile(paymentId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            String fileName = payment.getFileName();
            // Remove trailing underscore if present
            if (fileName != null && fileName.endsWith("_")) {
                fileName = fileName.substring(0, fileName.length() - 1);
            }
            headers.setContentDispositionFormData("attachment", fileName);
            return new ResponseEntity<>(fileContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    
    @GetMapping("/person/{personId}/latest-file")
    public ResponseEntity<byte[]> getLatestFileByPerson(@PathVariable Long personId) {
        try {
            PaymentDTO latestPayment = paymentService.getLatestPaymentByPerson(personId);
            if (latestPayment == null) {
                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
            }
            byte[] fileContent = paymentService.getFile(latestPayment.getId());
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            String fileName = latestPayment.getFileName();
            // Remove trailing underscore if present
            if (fileName != null && fileName.endsWith("_")) {
                fileName = fileName.substring(0, fileName.length() - 1);
            }
            headers.setContentDispositionFormData("attachment", fileName);
            return new ResponseEntity<>(fileContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    
    @GetMapping("/person/{personId}/summary")
    public ResponseEntity<PaymentSummaryDTO> getPaymentSummary(@PathVariable Long personId) {
        try {
            logger.debug("Getting payment summary for person ID: {}", personId);
            PaymentSummaryDTO summary = paymentService.getPaymentSummary(personId);
            if (summary == null) {
                logger.warn("Payment summary is null for person ID: {}", personId);
                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(summary, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error getting payment summary for person ID {}: {}", personId, e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/receipt-files/{receiptFileId}")
    public ResponseEntity<byte[]> getReceiptFile(@PathVariable Long receiptFileId) {
        try {
            byte[] fileContent = paymentService.getReceiptFile(receiptFileId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            
            com.ledger.entity.ReceiptFile receiptFile = paymentService.getReceiptFileEntity(receiptFileId);
            String fileName = receiptFile.getFileName();
            if (fileName != null && fileName.endsWith("_")) {
                fileName = fileName.substring(0, fileName.length() - 1);
            }
            headers.setContentDispositionFormData("attachment", fileName);
            return new ResponseEntity<>(fileContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    
    @GetMapping("/{paymentId}/item-image")
    public ResponseEntity<byte[]> getItemImage(@PathVariable Long paymentId) {
        try {
            PaymentDTO payment = paymentService.getPaymentById(paymentId);
            if (payment == null || payment.getItemImageName() == null) {
                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
            }
            byte[] imageContent = paymentService.getItemImage(paymentId);
            HttpHeaders headers = new HttpHeaders();
            
            // Determine content type based on file extension
            String contentType = MediaType.IMAGE_JPEG_VALUE;
            String fileName = payment.getItemImageName().toLowerCase();
            if (fileName.endsWith(".png")) {
                contentType = MediaType.IMAGE_PNG_VALUE;
            } else if (fileName.endsWith(".gif")) {
                contentType = MediaType.IMAGE_GIF_VALUE;
            } else if (fileName.endsWith(".webp")) {
                contentType = "image/webp";
            }
            
            headers.setContentType(MediaType.parseMediaType(contentType));
            return new ResponseEntity<>(imageContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    
    @GetMapping("/person/{personId}/history")
    public ResponseEntity<Map<String, Object>> getPaymentHistory(
            @PathVariable Long personId,
            @RequestParam String fromDate,
            @RequestParam String toDate,
            @RequestParam(value = "status", required = false) String status) {
        try {
            logger.debug("getPaymentHistory endpoint called: personId={}, fromDate={}, toDate={}, status={}", personId, fromDate, toDate, status);
            
            // Handle different date formats
            LocalDate from = parseDate(fromDate);
            LocalDate to = parseDate(toDate);
            
            if (from == null || to == null) {
                logger.error("Invalid date format. fromDate={}, toDate={}", fromDate, toDate);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            if (from.isAfter(to)) {
                logger.error("From date is after to date. from={}, to={}", from, to);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate that dates are not in the future
            LocalDate today = LocalDate.now();
            if (from.isAfter(today)) {
                logger.error("From date is in the future. from={}, today={}", from, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            if (to.isAfter(today)) {
                logger.error("To date is in the future. to={}, today={}", to, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate status if provided
            if (status != null && !status.trim().isEmpty()) {
                if (!status.equals("OPEN") && !status.equals("CLOSED")) {
                    logger.error("Invalid status value: {}", status);
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            Map<String, Object> history = paymentService.getPaymentHistoryByDateRange(personId, from, to, status);
            int paymentCount = history != null && history.get("payments") != null ? ((List<?>) history.get("payments")).size() : 0;
            logger.debug("History map returned with {} payments", paymentCount);
            return new ResponseEntity<>(history, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error in getPaymentHistory: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getAllPaymentsHistory(
            @RequestParam String fromDate,
            @RequestParam String toDate,
            @RequestParam(value = "status", required = false) String status) {
        try {
            logger.debug("getAllPaymentsHistory endpoint called: fromDate={}, toDate={}, status={}", fromDate, toDate, status);
            
            // Handle different date formats
            LocalDate from = parseDate(fromDate);
            LocalDate to = parseDate(toDate);
            
            if (from == null || to == null) {
                logger.error("Invalid date format. fromDate={}, toDate={}", fromDate, toDate);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            if (from.isAfter(to)) {
                logger.error("From date is after to date. from={}, to={}", from, to);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate that dates are not in the future
            LocalDate today = LocalDate.now();
            if (from.isAfter(today)) {
                logger.error("From date is in the future. from={}, today={}", from, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            if (to.isAfter(today)) {
                logger.error("To date is in the future. to={}, today={}", to, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate status if provided
            if (status != null && !status.trim().isEmpty()) {
                if (!status.equals("OPEN") && !status.equals("CLOSED")) {
                    logger.error("Invalid status value: {}", status);
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            Map<String, Object> history = paymentService.getAllPaymentsHistoryByDateRange(from, to, status);
            int paymentCount = history != null && history.get("payments") != null ? ((List<?>) history.get("payments")).size() : 0;
            logger.debug("History map returned with {} payments (all persons)", paymentCount);
            return new ResponseEntity<>(history, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error in getAllPaymentsHistory: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    // Helper method to parse dates in multiple formats
    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        
        // Try ISO format first (YYYY-MM-DD)
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (Exception e) {
            // Try other common formats
            try {
                // Try DD/MM/YYYY or DD-MM-YYYY
                String[] parts = dateStr.trim().split("[/-]");
                if (parts.length == 3) {
                    int day = Integer.parseInt(parts[0]);
                    int month = Integer.parseInt(parts[1]);
                    int year = Integer.parseInt(parts[2]);
                    return LocalDate.of(year, month, day);
                }
            } catch (Exception e2) {
                logger.debug("Failed to parse date: {}, error: {}", dateStr, e2.getMessage());
            }
        }
        return null;
    }
    
    @GetMapping("/person/{personId}/history/pdf")
    public ResponseEntity<byte[]> downloadPaymentHistoryPDF(
            @PathVariable Long personId,
            @RequestParam String fromDate,
            @RequestParam String toDate,
            @RequestParam(value = "status", required = false) String status) {
        try {
            LocalDate from = LocalDate.parse(fromDate);
            LocalDate to = LocalDate.parse(toDate);
            
            // Validate date range
            if (from.isAfter(to)) {
                logger.error("From date is after to date. from={}, to={}", from, to);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate that dates are not in the future
            LocalDate today = LocalDate.now();
            if (from.isAfter(today)) {
                logger.error("From date is in the future. from={}, today={}", from, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            if (to.isAfter(today)) {
                logger.error("To date is in the future. to={}, today={}", to, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate status if provided
            if (status != null && !status.trim().isEmpty()) {
                if (!status.equals("OPEN") && !status.equals("CLOSED")) {
                    logger.error("Invalid status value: {}", status);
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            byte[] htmlBytes = paymentService.generatePaymentHistoryPDF(personId, from, to, status);
            
            HttpHeaders headers = new HttpHeaders();
            // Return as HTML - browser can print to PDF using Ctrl+P or File > Print > Save as PDF
            headers.setContentType(MediaType.TEXT_HTML);
            String fileName = String.format("payment_history_%d_%s_to_%s.html", personId, fromDate, toDate);
            headers.setContentDispositionFormData("attachment", fileName);
            
            return new ResponseEntity<>(htmlBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error generating PDF: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/history/pdf")
    public ResponseEntity<byte[]> downloadAllPaymentsHistoryPDF(
            @RequestParam String fromDate,
            @RequestParam String toDate,
            @RequestParam(value = "status", required = false) String status) {
        try {
            LocalDate from = LocalDate.parse(fromDate);
            LocalDate to = LocalDate.parse(toDate);
            
            // Validate date range
            if (from.isAfter(to)) {
                logger.error("From date is after to date. from={}, to={}", from, to);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate that dates are not in the future
            LocalDate today = LocalDate.now();
            if (from.isAfter(today)) {
                logger.error("From date is in the future. from={}, today={}", from, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            if (to.isAfter(today)) {
                logger.error("To date is in the future. to={}, today={}", to, today);
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Validate status if provided
            if (status != null && !status.trim().isEmpty()) {
                if (!status.equals("OPEN") && !status.equals("CLOSED")) {
                    logger.error("Invalid status value: {}", status);
                    return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
                }
            }
            
            byte[] htmlBytes = paymentService.generateAllPaymentsHistoryPDF(from, to, status);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_HTML);
            String fileName = String.format("payment_history_all_%s_to_%s.html", fromDate, toDate);
            headers.setContentDispositionFormData("attachment", fileName);
            
            return new ResponseEntity<>(htmlBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Error generating PDF: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}

