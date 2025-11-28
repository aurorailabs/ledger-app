package com.ledger.repository;

import com.ledger.entity.Person;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {
    
    @Query("SELECT p FROM Person p WHERE (p.deleted = false OR p.deleted IS NULL) ORDER BY p.name")
    Page<Person> findAllOrderedByName(Pageable pageable);
    
    @Query("SELECT p FROM Person p WHERE (p.deleted = false OR p.deleted IS NULL) AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR p.phoneNumber LIKE CONCAT('%', :searchTerm, '%')) ORDER BY p.name")
    List<Person> findByNameOrPhoneContainingIgnoreCase(@Param("searchTerm") String searchTerm);
    
    @Query("SELECT p FROM Person p WHERE (p.deleted = false OR p.deleted IS NULL) AND LOWER(p.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) ORDER BY p.name")
    List<Person> findByNameContainingIgnoreCase(@Param("searchTerm") String searchTerm);
    
    @Query("SELECT p FROM Person p WHERE (p.deleted = false OR p.deleted IS NULL)")
    List<Person> findAllNotDeleted();
    
    @Query("SELECT p FROM Person p WHERE (p.deleted = false OR p.deleted IS NULL) " +
           "AND (:name IS NULL OR :name = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) " +
           "AND (:city IS NULL OR :city = '' OR LOWER(p.city) LIKE LOWER(CONCAT('%', :city, '%'))) " +
           "AND (:phone IS NULL OR :phone = '' OR p.phoneNumber LIKE CONCAT('%', :phone, '%')) " +
           "ORDER BY p.name")
    Page<Person> findByFilters(@Param("name") String name, 
                               @Param("city") String city, 
                               @Param("phone") String phone, 
                               Pageable pageable);
    
    @Query("SELECT COUNT(p) FROM Person p WHERE (p.deleted = false OR p.deleted IS NULL)")
    long countNotDeleted();
}

