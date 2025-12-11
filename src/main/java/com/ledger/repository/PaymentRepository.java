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
    
    @Query(value = "SELECT * FROM payments p WHERE p.person_id = :personId " +
           "AND p.transaction_date >= :fromDate AND p.transaction_date <= :toDate " +
           "ORDER BY p.transaction_date DESC", nativeQuery = true)
    List<Payment> findByPersonAndDateRangeNative(@Param("personId") Long personId, 
                                                   @Param("fromDate") java.time.LocalDateTime fromDate,
                                                   @Param("toDate") java.time.LocalDateTime toDate);
    
    @Query("SELECT p FROM Payment p WHERE p.person = :person " +
           "AND p.transactionDate >= :fromDate AND p.transactionDate <= :toDate " +
           "ORDER BY p.transactionDate DESC")
    List<Payment> findByPersonAndDateRange(@Param("person") Person person, 
                                           @Param("fromDate") java.time.LocalDateTime fromDate,
                                           @Param("toDate") java.time.LocalDateTime toDate);
    
    // Debug query to check all payments for a person
    @Query("SELECT p FROM Payment p WHERE p.person = :person ORDER BY p.transactionDate DESC")
    List<Payment> findAllByPerson(@Param("person") Person person);
    
    // Debug query using native SQL to check all payments for a person
    @Query(value = "SELECT * FROM payments WHERE person_id = :personId ORDER BY transaction_date DESC", nativeQuery = true)
    List<Payment> findAllByPersonIdNative(@Param("personId") Long personId);
    
    // Dashboard statistics queries
    @Query("SELECT COUNT(p) FROM Payment p")
    long countAllPayments();
    
    @Query("SELECT COALESCE(SUM(CASE WHEN p.type = 'CREDIT' THEN p.amount ELSE -p.amount END), 0) FROM Payment p")
    BigDecimal calculateTotalBalanceAll();
    
    @Query("SELECT COALESCE(SUM(CASE WHEN p.type = 'CREDIT' THEN p.grams ELSE -p.grams END), 0) " +
           "FROM Payment p WHERE p.itemType = 'GOLD' AND p.grams IS NOT NULL")
    BigDecimal calculateTotalGoldBalance();
    
    // Query to find all payments by date range (all persons)
    @Query("SELECT p FROM Payment p WHERE p.transactionDate >= :fromDate AND p.transactionDate <= :toDate " +
           "ORDER BY p.transactionDate DESC")
    List<Payment> findByDateRange(@Param("fromDate") java.time.LocalDateTime fromDate,
                                   @Param("toDate") java.time.LocalDateTime toDate);
    
    // Native query for all payments by date range
    @Query(value = "SELECT * FROM payments WHERE transaction_date >= :fromDate AND transaction_date <= :toDate " +
           "ORDER BY transaction_date DESC", nativeQuery = true)
    List<Payment> findByDateRangeNative(@Param("fromDate") java.time.LocalDateTime fromDate,
                                         @Param("toDate") java.time.LocalDateTime toDate);
    
    // Check if person has any payments
    @Query("SELECT COUNT(p) > 0 FROM Payment p WHERE p.person.id = :personId")
    boolean existsByPersonId(@Param("personId") Long personId);
}

