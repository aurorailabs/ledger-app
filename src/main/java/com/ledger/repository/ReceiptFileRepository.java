package com.ledger.repository;

import com.ledger.entity.ReceiptFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReceiptFileRepository extends JpaRepository<ReceiptFile, Long> {
    
    List<ReceiptFile> findByPaymentId(Long paymentId);
}

