package com.ledger.service;

import com.ledger.dto.PersonDTO;
import com.ledger.dto.PersonSummaryDTO;
import com.ledger.entity.Person;
import com.ledger.entity.PersonType;
import com.ledger.entity.Payment;
import com.ledger.entity.PaymentType;
import com.ledger.repository.PersonRepository;
import com.ledger.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PersonService {
    
    @Autowired
    private PersonRepository personRepository;
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    public PersonDTO createPerson(PersonDTO personDTO) {
        Person person = new Person(
            personDTO.getName(),
            personDTO.getType(),
            personDTO.getStreet(),
            personDTO.getHouseNumber(),
            personDTO.getNearbyLocation(),
            personDTO.getMandal(),
            personDTO.getDistrict(),
            personDTO.getState(),
            personDTO.getPinCode(),
            personDTO.getCountry()
        );
        Person savedPerson = personRepository.save(person);
        return convertToDTO(savedPerson);
    }
    
    public List<PersonDTO> getAllPersons() {
        return personRepository.findAll().stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }
    
    public Page<PersonSummaryDTO> getPersonSummaries(Pageable pageable) {
        Page<Person> persons = personRepository.findAllOrderedByName(pageable);
        
        return persons.map(person -> {
            List<Payment> payments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
            Payment lastPayment = payments.isEmpty() ? null : payments.get(0);
            
            BigDecimal balance = paymentRepository.calculateTotalBalance(person);
            
            return new PersonSummaryDTO(
                person.getId(),
                person.getName(),
                person.getType(),
                lastPayment != null ? lastPayment.getType() : null,
                balance,
                lastPayment != null ? lastPayment.getFileName() : null,
                lastPayment != null ? lastPayment.getId() : null,
                lastPayment != null ? lastPayment.getTransactionDate() : null
            );
        });
    }
    
    public PersonDTO getPersonById(Long id) {
        Person person = personRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + id));
        return convertToDTO(person);
    }
    
    public Page<PersonSummaryDTO> searchPersonSummaries(String searchTerm, Pageable pageable) {
        List<Person> matchingPersons = personRepository.findByNameContainingIgnoreCase(searchTerm);
        
        // Convert to PersonSummaryDTO
        List<PersonSummaryDTO> summaries = matchingPersons.stream().map(person -> {
            List<Payment> payments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
            Payment lastPayment = payments.isEmpty() ? null : payments.get(0);
            
            BigDecimal balance = paymentRepository.calculateTotalBalance(person);
            
            return new PersonSummaryDTO(
                person.getId(),
                person.getName(),
                person.getType(),
                lastPayment != null ? lastPayment.getType() : null,
                balance,
                lastPayment != null ? lastPayment.getFileName() : null,
                lastPayment != null ? lastPayment.getId() : null,
                lastPayment != null ? lastPayment.getTransactionDate() : null
            );
        }).collect(Collectors.toList());
        
        // Manual pagination
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), summaries.size());
        List<PersonSummaryDTO> pageContent = summaries.subList(start, end);
        
        return new org.springframework.data.domain.PageImpl<>(pageContent, pageable, summaries.size());
    }
    
    public List<String> searchPersonNames(String searchTerm) {
        List<Person> matchingPersons = personRepository.findByNameContainingIgnoreCase(searchTerm);
        return matchingPersons.stream()
            .map(Person::getName)
            .limit(10) // Limit to 10 suggestions
            .collect(Collectors.toList());
    }
    
    private PersonDTO convertToDTO(Person person) {
        return new PersonDTO(
            person.getId(),
            person.getName(),
            person.getType(),
            person.getStreet(),
            person.getHouseNumber(),
            person.getNearbyLocation(),
            person.getMandal(),
            person.getDistrict(),
            person.getState(),
            person.getPinCode(),
            person.getCountry()
        );
    }
}

