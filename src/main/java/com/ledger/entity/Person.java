package com.ledger.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "persons")
public class Person {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private PersonType type;
    
    @Column
    private String street;
    
    @Column(name = "house_number")
    private String houseNumber;
    
    @Column(name = "nearby_location")
    private String nearbyLocation;
    
    @Column(name = "district")
    private String district;
    
    @Column(name = "city")
    private String city;
    
    @Column
    private String state;
    
    @Column(name = "pin_code")
    private String pinCode;
    
    @Column(nullable = false)
    private String country;
    
    @Column(name = "phone_number")
    private String phoneNumber;
    
    @Column(name = "alternative_phone_number")
    private String alternativePhoneNumber;
    
    @Column(name = "photo_name")
    private String photoName;
    
    @Column(name = "photo_path")
    private String photoPath;
    
    @Column(name = "photo_content_type")
    private String photoContentType;
    
    @Column(name = "deleted", nullable = false)
    private Boolean deleted = false;
    
    @OneToMany(mappedBy = "person", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Payment> payments;
    
    public Person() {
    }
    
    public Person(String name, PersonType type, String street, String houseNumber, 
                  String nearbyLocation, String district, String state, 
                  String pinCode, String country) {
        this.name = name;
        this.type = type;
        this.street = street;
        this.houseNumber = houseNumber;
        this.nearbyLocation = nearbyLocation;
        this.district = district;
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
    
    public List<Payment> getPayments() {
        return payments;
    }
    
    public void setPayments(List<Payment> payments) {
        this.payments = payments;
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
    
    public String getPhotoPath() {
        return photoPath;
    }
    
    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }
    
    public String getPhotoContentType() {
        return photoContentType;
    }
    
    public void setPhotoContentType(String photoContentType) {
        this.photoContentType = photoContentType;
    }
    
    public Boolean getDeleted() {
        return deleted;
    }
    
    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }
}

