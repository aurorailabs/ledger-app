package com.ledger.repository;

import com.ledger.entity.Payment;
import com.ledger.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    
    List<Payment> findByPersonOrderByTransactionDateDesc(Person person);
    
    @Query("SELECT COALESCE(SUM(CASE WHEN p.type = 'CREDIT' THEN p.amount ELSE -p.amount END), 0) " +
           "FROM Payment p WHERE p.person = :person AND p.transactionDate <= :date")
    BigDecimal calculateBalanceUpToDate(@Param("person") Person person, @Param("date") java.time.LocalDateTime date);
    
    @Query("SELECT COALESCE(SUM(CASE WHEN p.type = 'CREDIT' THEN p.amount ELSE -p.amount END), 0) " +
           "FROM Payment p WHERE p.person = :person")
    BigDecimal calculateTotalBalance(@Param("person") Person person);
    
    @Query("SELECT p FROM Payment p WHERE p.person = :person " +
           "AND p.transactionDate >= :fromDate AND p.transactionDate <= :toDate " +
           "ORDER BY p.transactionDate DESC")
    List<Payment> findByPersonAndDateRange(@Param("person") Person person, 
                                           @Param("fromDate") java.time.LocalDateTime fromDate,
                                           @Param("toDate") java.time.LocalDateTime toDate);
}

