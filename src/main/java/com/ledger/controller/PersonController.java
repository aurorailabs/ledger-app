package com.ledger.controller;

import com.ledger.dto.PersonDTO;
import com.ledger.dto.PersonSummaryDTO;
import com.ledger.metadata.StateDistrictMetadata;
import com.ledger.service.PersonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/persons")
@CrossOrigin(origins = "*")
public class PersonController {
    
    private static final Logger logger = LoggerFactory.getLogger(PersonController.class);
    
    @Autowired
    private PersonService personService;
    
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PersonDTO> createPerson(
            @RequestParam("name") String name,
            @RequestParam("type") String type,
            @RequestParam(value = "street", required = false) String street,
            @RequestParam(value = "houseNumber", required = false) String houseNumber,
            @RequestParam(value = "nearbyLocation", required = false) String nearbyLocation,
            @RequestParam(value = "district", required = false) String district,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "pinCode", required = false) String pinCode,
            @RequestParam("country") String country,
            @RequestParam(value = "phoneNumber", required = false) String phoneNumber,
            @RequestParam(value = "alternativePhoneNumber", required = false) String alternativePhoneNumber,
            @RequestParam(value = "photo", required = false) MultipartFile photo) {
        try {
            PersonDTO created = personService.createPerson(name, type, street, houseNumber, nearbyLocation,
                    district, city, state, pinCode, country, phoneNumber, alternativePhoneNumber, photo);
            return new ResponseEntity<>(created, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping
    public ResponseEntity<List<PersonDTO>> getAllPersons() {
        try {
            List<PersonDTO> persons = personService.getAllPersons();
            return new ResponseEntity<>(persons, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/summaries")
    public ResponseEntity<Page<PersonSummaryDTO>> getPersonSummaries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PersonSummaryDTO> summaries = personService.getPersonSummaries(pageable);
            return new ResponseEntity<>(summaries, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("Error in getPersonSummaries: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<PersonDTO> getPersonById(@PathVariable Long id) {
        try {
            PersonDTO person = personService.getPersonById(id);
            return new ResponseEntity<>(person, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    
    @GetMapping("/metadata/states")
    public ResponseEntity<List<String>> getStates() {
        try {
            List<String> states = StateDistrictMetadata.getStates();
            return new ResponseEntity<>(states, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/metadata/districts")
    public ResponseEntity<List<String>> getDistrictsByState(@RequestParam String state) {
        try {
            List<String> districts = StateDistrictMetadata.getDistrictsByState(state);
            return new ResponseEntity<>(districts, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/search/names")
    public ResponseEntity<List<String>> searchPersonNames(@RequestParam String q) {
        try {
            List<String> names = personService.searchPersonNames(q);
            return new ResponseEntity<>(names, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/search/summaries")
    public ResponseEntity<Page<PersonSummaryDTO>> searchPersonSummaries(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PersonSummaryDTO> summaries = personService.searchPersonSummaries(q, pageable);
            return new ResponseEntity<>(summaries, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("Error in searchPersonSummaries: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/summaries/filter")
    public ResponseEntity<Page<PersonSummaryDTO>> filterPersonSummaries(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String phone,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PersonSummaryDTO> summaries = personService.filterPersonSummaries(name, city, phone, pageable);
            return new ResponseEntity<>(summaries, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("Error in filterPersonSummaries: {}", e.getMessage(), e);
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PersonDTO> updatePerson(
            @PathVariable Long id,
            @RequestParam("name") String name,
            @RequestParam("type") String type,
            @RequestParam(value = "street", required = false) String street,
            @RequestParam(value = "houseNumber", required = false) String houseNumber,
            @RequestParam(value = "nearbyLocation", required = false) String nearbyLocation,
            @RequestParam(value = "district", required = false) String district,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "pinCode", required = false) String pinCode,
            @RequestParam("country") String country,
            @RequestParam("phoneNumber") String phoneNumber,
            @RequestParam(value = "alternativePhoneNumber", required = false) String alternativePhoneNumber,
            @RequestParam(value = "photo", required = false) MultipartFile photo) {
        try {
            PersonDTO updated = personService.updatePerson(id, name, type, street, houseNumber, nearbyLocation,
                    district, city, state, pinCode, country, phoneNumber, alternativePhoneNumber, photo);
            return new ResponseEntity<>(updated, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePerson(@PathVariable Long id) {
        try {
            personService.softDeletePerson(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            // Return error message if person has payments
            if (e.getMessage() != null && e.getMessage().contains("associated payment records")) {
                return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @GetMapping("/{personId}/photo")
    public ResponseEntity<byte[]> getPersonPhoto(@PathVariable Long personId) {
        try {
            byte[] photoContent = personService.getPersonPhoto(personId);
            if (photoContent == null) {
                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
            }
            
            PersonDTO person = personService.getPersonById(personId);
            HttpHeaders headers = new HttpHeaders();
            
            // Determine content type based on file extension
            String contentType = MediaType.IMAGE_JPEG_VALUE;
            if (person.getPhotoName() != null) {
                String fileName = person.getPhotoName().toLowerCase();
                if (fileName.endsWith(".png")) {
                    contentType = MediaType.IMAGE_PNG_VALUE;
                } else if (fileName.endsWith(".gif")) {
                    contentType = MediaType.IMAGE_GIF_VALUE;
                } else if (fileName.endsWith(".webp")) {
                    contentType = "image/webp";
                }
            }
            
            headers.setContentType(MediaType.parseMediaType(contentType));
            return new ResponseEntity<>(photoContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
}

