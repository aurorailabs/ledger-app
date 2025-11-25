package com.ledger.controller;

import com.ledger.service.CityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cities")
@CrossOrigin(origins = "*")
public class CityController {
    
    @Autowired
    private CityService cityService;
    
    @GetMapping
    public ResponseEntity<List<String>> getAllCities() {
        try {
            List<String> cities = cityService.getAllCityNames();
            return new ResponseEntity<>(cities, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PostMapping
    public ResponseEntity<Map<String, Object>> addCity(@RequestParam String name) {
        Map<String, Object> response = new HashMap<>();
        try {
            String cityName = cityService.addCity(name);
            response.put("success", true);
            response.put("message", "City added successfully");
            response.put("cityName", cityName);
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error adding city: " + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}

