package com.ledger.service;

import com.ledger.dto.PersonDTO;
import com.ledger.dto.PersonSummaryDTO;
import com.ledger.entity.Person;
import com.ledger.entity.PersonType;
import com.ledger.entity.Payment;
import com.ledger.entity.PaymentType;
import com.ledger.repository.PersonRepository;
import com.ledger.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PersonService {
    
    private static final Logger logger = LoggerFactory.getLogger(PersonService.class);
    
    @Autowired
    private PersonRepository personRepository;
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Value("${file.upload-dir}")
    private String uploadDir;
    
    public PersonDTO createPerson(String name, String type, String street, String houseNumber,
                                  String nearbyLocation, String district, String city, String state,
                                  String pinCode, String country, String phoneNumber,
                                  String alternativePhoneNumber, MultipartFile photo) throws IOException {
        PersonType personType = PersonType.valueOf(type.toUpperCase());
        
        Person person = new Person(
            name,
            personType,
            street,
            houseNumber,
            nearbyLocation,
            district,
            state,
            pinCode,
            country
        );
        
        // Set city
        person.setCity(city);
        
        // Set phone numbers
        person.setPhoneNumber(phoneNumber);
        person.setAlternativePhoneNumber(alternativePhoneNumber);
        
        // Save photo if provided
        if (photo != null && !photo.isEmpty()) {
            String photoName = photo.getOriginalFilename();
            String photoContentType = photo.getContentType();
            
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // Generate unique filename
            String uniquePhotoName = UUID.randomUUID().toString() + "_" + photoName;
            String photoPath = uploadPath.resolve(uniquePhotoName).toString();
            
            // Save photo
            Files.copy(photo.getInputStream(), Paths.get(photoPath));
            
            person.setPhotoName(photoName);
            person.setPhotoPath(photoPath);
            person.setPhotoContentType(photoContentType);
        }
        
        Person savedPerson = personRepository.save(person);
        return convertToDTO(savedPerson);
    }
    
    // Keep old method for backward compatibility if needed
    public PersonDTO createPerson(PersonDTO personDTO) {
        Person person = new Person(
            personDTO.getName(),
            personDTO.getType(),
            personDTO.getStreet(),
            personDTO.getHouseNumber(),
            personDTO.getNearbyLocation(),
            personDTO.getDistrict(),
            personDTO.getState(),
            personDTO.getPinCode(),
            personDTO.getCountry()
        );
        person.setPhoneNumber(personDTO.getPhoneNumber());
        person.setAlternativePhoneNumber(personDTO.getAlternativePhoneNumber());
        Person savedPerson = personRepository.save(person);
        return convertToDTO(savedPerson);
    }
    
    public List<PersonDTO> getAllPersons() {
        return personRepository.findAllNotDeleted().stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }
    
    public Page<PersonSummaryDTO> getPersonSummaries(Pageable pageable) {
        // Get all persons first (without pagination) to calculate balances and sort
        List<Person> allPersons = personRepository.findAllNotDeleted();
        
        // Convert to summaries, calculate balances, and sort by amount descending
        List<PersonSummaryDTO> allSummaries = allPersons.stream().map(person -> {
            List<Payment> payments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
            Payment lastPayment = payments.isEmpty() ? null : payments.get(0);
            
            BigDecimal balance = paymentRepository.calculateTotalBalance(person);
            
            // Calculate gold balance (sum of grams for GOLD items)
            BigDecimal goldBalance = payments.stream()
                .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
                .map(p -> {
                    // For CREDIT, add grams; for DEBIT, subtract grams
                    if (p.getType() == com.ledger.entity.PaymentType.CREDIT) {
                        return p.getGrams();
                    } else {
                        return p.getGrams().negate();
                    }
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            PersonSummaryDTO summary = new PersonSummaryDTO(
                person.getId(),
                person.getName(),
                person.getType(),
                lastPayment != null ? lastPayment.getType() : null,
                balance,
                lastPayment != null ? lastPayment.getFileName() : null,
                lastPayment != null ? lastPayment.getId() : null,
                lastPayment != null ? lastPayment.getTransactionDate() : null
            );
            summary.setPhoneNumber(person.getPhoneNumber());
            summary.setDistrict(person.getDistrict());
            String cityValue = person.getCity();
            logger.debug("Person ID={}, City={}, Street={}", person.getId(), cityValue, person.getStreet());
            summary.setCity(cityValue);
            summary.setGoldBalance(goldBalance);
            summary.setHasPayments(!payments.isEmpty());
            return summary;
        })
        .sorted(Comparator.comparing(
            (PersonSummaryDTO summary) -> summary.getAmount() != null ? summary.getAmount() : BigDecimal.ZERO,
            Comparator.reverseOrder()
        ))
        .collect(Collectors.toList());
        
        // Apply pagination to sorted results
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allSummaries.size());
        List<PersonSummaryDTO> pageContent = start < allSummaries.size() 
            ? allSummaries.subList(start, end) 
            : List.of();
        
        return new PageImpl<>(pageContent, pageable, allSummaries.size());
    }
    
    public PersonDTO getPersonById(Long id) {
        Person person = personRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + id));
        
        // Check if person is deleted
        if (person.getDeleted() != null && person.getDeleted()) {
            throw new RuntimeException("Person has been deleted");
        }
        
        return convertToDTO(person);
    }
    
    public Page<PersonSummaryDTO> searchPersonSummaries(String searchTerm, Pageable pageable) {
        List<Person> matchingPersons = personRepository.findByNameOrPhoneContainingIgnoreCase(searchTerm);
        
        // Convert to PersonSummaryDTO
        List<PersonSummaryDTO> summaries = matchingPersons.stream().map(person -> {
            List<Payment> payments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
            Payment lastPayment = payments.isEmpty() ? null : payments.get(0);
            
            BigDecimal balance = paymentRepository.calculateTotalBalance(person);
            
            // Calculate gold balance (sum of grams for GOLD items)
            BigDecimal goldBalance = payments.stream()
                .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
                .map(p -> {
                    // For CREDIT, add grams; for DEBIT, subtract grams
                    if (p.getType() == com.ledger.entity.PaymentType.CREDIT) {
                        return p.getGrams();
                    } else {
                        return p.getGrams().negate();
                    }
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            PersonSummaryDTO summary = new PersonSummaryDTO(
                person.getId(),
                person.getName(),
                person.getType(),
                lastPayment != null ? lastPayment.getType() : null,
                balance,
                lastPayment != null ? lastPayment.getFileName() : null,
                lastPayment != null ? lastPayment.getId() : null,
                lastPayment != null ? lastPayment.getTransactionDate() : null
            );
            summary.setPhoneNumber(person.getPhoneNumber());
            summary.setDistrict(person.getDistrict());
            String cityValue = person.getCity();
            logger.debug("SEARCH: Person ID={}, City={}, Street={}", person.getId(), cityValue, person.getStreet());
            summary.setCity(cityValue);
            summary.setGoldBalance(goldBalance);
            summary.setHasPayments(!payments.isEmpty());
            return summary;
        }).collect(Collectors.toList());
        
        // Manual pagination
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), summaries.size());
        List<PersonSummaryDTO> pageContent = summaries.subList(start, end);
        
        return new org.springframework.data.domain.PageImpl<>(pageContent, pageable, summaries.size());
    }
    
    public Page<PersonSummaryDTO> filterPersonSummaries(String name, String city, String phone, Pageable pageable) {
        // Get all matching persons first (without pagination) to calculate balances and sort
        // Use a large page size to get all results, then we'll sort and paginate
        Pageable largePageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Person> personsPage = personRepository.findByFilters(name, city, phone, largePageable);
        List<Person> persons = personsPage.getContent();
        
        // Convert to summaries, calculate balances, and sort by amount descending
        List<PersonSummaryDTO> allSummaries = persons.stream().map(person -> {
            List<Payment> payments = paymentRepository.findByPersonOrderByTransactionDateDesc(person);
            Payment lastPayment = payments.isEmpty() ? null : payments.get(0);
            
            BigDecimal balance = paymentRepository.calculateTotalBalance(person);
            
            // Calculate gold balance (sum of grams for GOLD items)
            BigDecimal goldBalance = payments.stream()
                .filter(p -> p.getItemType() != null && "GOLD".equalsIgnoreCase(p.getItemType()) && p.getGrams() != null)
                .map(p -> {
                    // For CREDIT, add grams; for DEBIT, subtract grams
                    if (p.getType() == com.ledger.entity.PaymentType.CREDIT) {
                        return p.getGrams();
                    } else {
                        return p.getGrams().negate();
                    }
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            PersonSummaryDTO summary = new PersonSummaryDTO(
                person.getId(),
                person.getName(),
                person.getType(),
                lastPayment != null ? lastPayment.getType() : null,
                balance,
                lastPayment != null ? lastPayment.getFileName() : null,
                lastPayment != null ? lastPayment.getId() : null,
                lastPayment != null ? lastPayment.getTransactionDate() : null
            );
            summary.setPhoneNumber(person.getPhoneNumber());
            summary.setDistrict(person.getDistrict());
            summary.setCity(person.getCity());
            summary.setGoldBalance(goldBalance);
            summary.setHasPayments(!payments.isEmpty());
            return summary;
        })
        .sorted(Comparator.comparing(
            (PersonSummaryDTO summary) -> summary.getAmount() != null ? summary.getAmount() : BigDecimal.ZERO,
            Comparator.reverseOrder()
        ))
        .collect(Collectors.toList());
        
        // Apply pagination to sorted results
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allSummaries.size());
        List<PersonSummaryDTO> pageContent = start < allSummaries.size() 
            ? allSummaries.subList(start, end) 
            : List.of();
        
        return new PageImpl<>(pageContent, pageable, allSummaries.size());
    }
    
    public List<String> searchPersonNames(String searchTerm) {
        List<Person> matchingPersons = personRepository.findByNameOrPhoneContainingIgnoreCase(searchTerm);
        return matchingPersons.stream()
            .map(Person::getName)
            .limit(10) // Limit to 10 suggestions
            .collect(Collectors.toList());
    }
    
    public PersonDTO updatePerson(Long id, String name, String type, String street, String houseNumber,
                                  String nearbyLocation, String district, String city, String state,
                                  String pinCode, String country, String phoneNumber,
                                  String alternativePhoneNumber, MultipartFile photo) throws IOException {
        Person person = personRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + id));
        
        if (person.getDeleted()) {
            throw new RuntimeException("Cannot update deleted person");
        }
        
        PersonType personType = PersonType.valueOf(type.toUpperCase());
        
        person.setName(name);
        person.setType(personType);
        person.setStreet(street);
        person.setHouseNumber(houseNumber);
        person.setNearbyLocation(nearbyLocation);
        person.setDistrict(district);
        person.setCity(city);
        person.setState(state);
        person.setPinCode(pinCode);
        person.setCountry(country);
        person.setPhoneNumber(phoneNumber);
        person.setAlternativePhoneNumber(alternativePhoneNumber);
        
        // Update photo if provided
        if (photo != null && !photo.isEmpty()) {
            String photoName = photo.getOriginalFilename();
            String photoContentType = photo.getContentType();
            
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // Generate unique filename
            String uniquePhotoName = UUID.randomUUID().toString() + "_" + photoName;
            String photoPath = uploadPath.resolve(uniquePhotoName).toString();
            
            // Save photo
            Files.copy(photo.getInputStream(), Paths.get(photoPath));
            
            person.setPhotoName(photoName);
            person.setPhotoPath(photoPath);
            person.setPhotoContentType(photoContentType);
        }
        
        Person savedPerson = personRepository.save(person);
        return convertToDTO(savedPerson);
    }
    
    public void softDeletePerson(Long id) {
        Person person = personRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + id));
        
        // Check if person has any payments
        boolean hasPayments = paymentRepository.existsByPersonId(id);
        if (hasPayments) {
            throw new RuntimeException("Cannot delete person. This person has associated payment records.");
        }
        
        person.setDeleted(true);
        personRepository.save(person);
    }
    
    public byte[] getPersonPhoto(Long personId) throws IOException {
        Person person = personRepository.findById(personId)
            .orElseThrow(() -> new RuntimeException("Person not found with id: " + personId));
        
        if (person.getPhotoPath() == null) {
            return null;
        }
        
        Path photoPath = Paths.get(person.getPhotoPath());
        return Files.readAllBytes(photoPath);
    }
    
    private PersonDTO convertToDTO(Person person) {
        PersonDTO dto = new PersonDTO(
            person.getId(),
            person.getName(),
            person.getType(),
            person.getStreet(),
            person.getHouseNumber(),
            person.getNearbyLocation(),
            person.getDistrict(),
            person.getCity(),
            person.getState(),
            person.getPinCode(),
            person.getCountry()
        );
        dto.setPhoneNumber(person.getPhoneNumber());
        dto.setAlternativePhoneNumber(person.getAlternativePhoneNumber());
        dto.setPhotoName(person.getPhotoName());
        return dto;
    }
}

