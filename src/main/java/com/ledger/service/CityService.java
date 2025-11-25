package com.ledger.service;

import com.ledger.entity.City;
import com.ledger.repository.CityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CityService {
    
    @Autowired
    private CityRepository cityRepository;
    
    public List<String> getAllCityNames() {
        return cityRepository.findAllByOrderByNameAsc()
                .stream()
                .map(City::getName)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public String addCity(String cityName) {
        if (cityName == null || cityName.trim().isEmpty()) {
            throw new IllegalArgumentException("City name cannot be empty");
        }
        
        String trimmedName = cityName.trim();
        
        // Check if city already exists (case-insensitive)
        if (cityRepository.findByNameIgnoreCase(trimmedName).isPresent()) {
            throw new IllegalArgumentException("City already exists: " + trimmedName);
        }
        
        City city = new City(trimmedName);
        City savedCity = cityRepository.save(city);
        return savedCity.getName();
    }
}

