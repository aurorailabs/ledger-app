package com.ledger.controller;

import com.ledger.dto.PaymentDTO;
import com.ledger.dto.PaymentSummaryDTO;
import com.ledger.entity.PaymentType;
import com.ledger.service.PaymentService;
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
    
    @Autowired
    private PaymentService paymentService;
    
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PaymentDTO> createPayment(
            @RequestParam("personId") Long personId,
            @RequestParam("type") String type,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "itemType", required = false) String itemType,
            @RequestParam(value = "itemImage", required = false) MultipartFile itemImage,
            @RequestParam(value = "grams", required = false) BigDecimal grams) {
        try {
            System.out.println("=== Payment Controller Debug ===");
            System.out.println("Raw itemType parameter received: " + (itemType == null ? "null" : "'" + itemType + "'"));
            
            // Validate itemType (required field)
            if (itemType == null || itemType.trim().isEmpty()) {
                System.err.println("ERROR: itemType is required but was null or empty!");
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }
            
            // Trim and use the itemType value
            String finalItemType = itemType.trim();
            System.out.println("itemType validated and set to: '" + finalItemType + "'");
            
            System.out.println("itemImage == null: " + (itemImage == null));
            if (itemImage != null) {
                System.out.println("itemImage.isEmpty(): " + itemImage.isEmpty());
                if (!itemImage.isEmpty()) {
                    System.out.println("itemImage.getOriginalFilename(): " + itemImage.getOriginalFilename());
                    System.out.println("itemImage.getSize(): " + itemImage.getSize());
                    System.out.println("itemImage.getContentType(): " + itemImage.getContentType());
                }
            }
            
            PaymentType paymentType = PaymentType.valueOf(type.toUpperCase());
            PaymentDTO payment = paymentService.createPayment(personId, paymentType, amount, file, finalItemType, itemImage, grams);
            return new ResponseEntity<>(payment, HttpStatus.CREATED);
        } catch (Exception e) {
            System.err.println("Error creating payment: " + e.getMessage());
            e.printStackTrace();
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
            PaymentSummaryDTO summary = paymentService.getPaymentSummary(personId);
            return new ResponseEntity<>(summary, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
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
            @RequestParam String toDate) {
        try {
            LocalDate from = LocalDate.parse(fromDate);
            LocalDate to = LocalDate.parse(toDate);
            Map<String, Object> history = paymentService.getPaymentHistoryByDateRange(personId, from, to);
            return new ResponseEntity<>(history, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/person/{personId}/history/pdf")
    public ResponseEntity<byte[]> downloadPaymentHistoryPDF(
            @PathVariable Long personId,
            @RequestParam String fromDate,
            @RequestParam String toDate) {
        try {
            LocalDate from = LocalDate.parse(fromDate);
            LocalDate to = LocalDate.parse(toDate);
            byte[] htmlBytes = paymentService.generatePaymentHistoryPDF(personId, from, to);
            
            HttpHeaders headers = new HttpHeaders();
            // Return as HTML - browser can print to PDF using Ctrl+P or File > Print > Save as PDF
            headers.setContentType(MediaType.TEXT_HTML);
            String fileName = String.format("payment_history_%d_%s_to_%s.html", personId, fromDate, toDate);
            headers.setContentDispositionFormData("attachment", fileName);
            
            return new ResponseEntity<>(htmlBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}

