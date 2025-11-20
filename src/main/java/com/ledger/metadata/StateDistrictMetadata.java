package com.ledger.metadata;

import java.util.*;

public class StateDistrictMetadata {
    
    private static final Map<String, List<String>> STATE_DISTRICTS = new HashMap<>();
    
    static {
        // Andhra Pradesh
        STATE_DISTRICTS.put("Andhra Pradesh", Arrays.asList(
            "Alluri Sitarama Raju", "Anakapalli", "Anantapur", "Annamayya", "Bapatla", 
            "Chittoor", "East Godavari", "Eluru", "Guntur", "Kakinada", "Konaseema", 
            "Krishna", "Kurnool", "Nandyal", "NTR", "Palnadu", "Parvathipuram Manyam", 
            "Prakasam", "SPSR Nellore", "Sri Sathya Sai", "Srikakulam", "Tirupati", 
            "Visakhapatnam", "Vizianagaram", "West Godavari", "YSR Kadapa"
        ));
        
        // Karnataka
        STATE_DISTRICTS.put("Karnataka", Arrays.asList(
            "Bagalkot", "Ballari", "Belagavi", "Bengaluru Rural", "Bengaluru Urban", 
            "Bidar", "Chamarajanagar", "Chikkaballapur", "Chikkamagaluru", "Chitradurga", 
            "Dakshina Kannada", "Davangere", "Dharwad", "Gadag", "Kalaburagi", "Hassan", 
            "Haveri", "Kodagu", "Kolar", "Koppal", "Mandya", "Mysuru", "Raichur", 
            "Ramanagara", "Shivamogga", "Tumakuru", "Udupi", "Uttara Kannada", 
            "Vijayanagara", "Vijayapura", "Yadgir"
        ));
        
        // Kerala
        STATE_DISTRICTS.put("Kerala", Arrays.asList(
            "Alappuzha", "Ernakulam", "Idukki", "Kannur", "Kasaragod", "Kollam", 
            "Kottayam", "Kozhikode", "Malappuram", "Palakkad", "Pathanamthitta", 
            "Thiruvananthapuram", "Thrissur", "Wayanad"
        ));
        
        // Tamil Nadu
        STATE_DISTRICTS.put("Tamil Nadu", Arrays.asList(
            "Ariyalur", "Chengalpattu", "Chennai", "Coimbatore", "Cuddalore", 
            "Dharmapuri", "Dindigul", "Erode", "Kallakurichi", "Kanchipuram", 
            "Kanyakumari", "Karur", "Krishnagiri", "Madurai", "Mayiladuthurai", 
            "Nagapattinam", "Namakkal", "Nilgiris", "Perambalur", "Pudukkottai", 
            "Ramanathapuram", "Ranipet", "Salem", "Sivaganga", "Tenkasi", "Thanjavur", 
            "Theni", "Thoothukudi", "Tiruchirappalli", "Tirunelveli", "Tirupathur", 
            "Tiruppur", "Tiruvallur", "Tiruvannamalai", "Tiruvarur", "Vellore", 
            "Viluppuram", "Virudhunagar"
        ));
        
        // Telangana
        STATE_DISTRICTS.put("Telangana", Arrays.asList(
            "Adilabad", "Bhadradri Kothagudem", "Hyderabad", "Jagtial", "Jangaon", 
            "Jayashankar Bhupalpally", "Jogulamba Gadwal", "Kamareddy", "Karimnagar", 
            "Khammam", "Komaram Bheem", "Mahabubabad", "Mahabubnagar", "Mancherial", 
            "Medak", "Medchal–Malkajgiri", "Mulugu", "Nagarkurnool", "Nalgonda", 
            "Narayanpet", "Nirmal", "Nizamabad", "Peddapalli", "Rajanna Sircilla", 
            "Ranga Reddy", "Sangareddy", "Siddipet", "Suryapet", "Vikarabad", 
            "Wanaparthy", "Warangal", "Hanamkonda", "Yadadri Bhuvanagiri"
        ));
    }
    
    public static List<String> getStates() {
        return new ArrayList<>(STATE_DISTRICTS.keySet());
    }
    
    public static List<String> getDistrictsByState(String state) {
        return STATE_DISTRICTS.getOrDefault(state, new ArrayList<>());
    }
    
    public static Map<String, List<String>> getAllStateDistricts() {
        return new HashMap<>(STATE_DISTRICTS);
    }
}

