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
import java.util.List;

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
            @RequestParam(value = "file", required = false) MultipartFile file) {
        try {
            PaymentType paymentType = PaymentType.valueOf(type.toUpperCase());
            PaymentDTO payment = paymentService.createPayment(personId, paymentType, amount, file);
            return new ResponseEntity<>(payment, HttpStatus.CREATED);
        } catch (Exception e) {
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
}

