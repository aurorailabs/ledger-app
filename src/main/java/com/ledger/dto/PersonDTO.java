package com.ledger.dto;

import com.ledger.entity.PersonType;

public class PersonDTO {
    private Long id;
    private String name;
    private PersonType type;
    private String street;
    private String houseNumber;
    private String nearbyLocation;
    private String district;
    private String city;
    private String state;
    private String pinCode;
    private String country;
    private String phoneNumber;
    private String alternativePhoneNumber;
    private String photoName;
    
    public PersonDTO() {
    }
    
    public PersonDTO(Long id, String name, PersonType type, String street, String houseNumber,
                     String nearbyLocation, String district, String city, String state,
                     String pinCode, String country) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.street = street;
        this.houseNumber = houseNumber;
        this.nearbyLocation = nearbyLocation;
        this.district = district;
        this.city = city;
        this.state = state;
        this.pinCode = pinCode;
        this.country = country;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public PersonType getType() {
        return type;
    }
    
    public void setType(PersonType type) {
        this.type = type;
    }
    
    public String getStreet() {
        return street;
    }
    
    public void setStreet(String street) {
        this.street = street;
    }
    
    public String getState() {
        return state;
    }
    
    public void setState(String state) {
        this.state = state;
    }
    
    public String getCountry() {
        return country;
    }
    
    public void setCountry(String country) {
        this.country = country;
    }
    
    public String getHouseNumber() {
        return houseNumber;
    }
    
    public void setHouseNumber(String houseNumber) {
        this.houseNumber = houseNumber;
    }
    
    public String getNearbyLocation() {
        return nearbyLocation;
    }
    
    public void setNearbyLocation(String nearbyLocation) {
        this.nearbyLocation = nearbyLocation;
    }
    
    public String getDistrict() {
        return district;
    }
    
    public void setDistrict(String district) {
        this.district = district;
    }
    
    public String getCity() {
        return city;
    }
    
    public void setCity(String city) {
        this.city = city;
    }
    
    public String getPinCode() {
        return pinCode;
    }
    
    public void setPinCode(String pinCode) {
        this.pinCode = pinCode;
    }
    
    public String getPhoneNumber() {
        return phoneNumber;
    }
    
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
    
    public String getAlternativePhoneNumber() {
        return alternativePhoneNumber;
    }
    
    public void setAlternativePhoneNumber(String alternativePhoneNumber) {
        this.alternativePhoneNumber = alternativePhoneNumber;
    }
    
    public String getPhotoName() {
        return photoName;
    }
    
    public void setPhotoName(String photoName) {
        this.photoName = photoName;
    }
}

