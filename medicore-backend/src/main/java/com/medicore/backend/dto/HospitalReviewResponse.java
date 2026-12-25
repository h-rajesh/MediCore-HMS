
package com.medicore.backend.dto;

public class HospitalReviewResponse {

    private Long hospitalId;
    private String name;
    private String registrationNumber;
    private String email;
    private String phone;
    private String address;
    private String city;
    private String state;
    private String country;
    private String status;

    public HospitalReviewResponse(
            Long hospitalId,
            String name,
            String registrationNumber,
            String email,
            String phone,
            String address,
            String city,
            String state,
            String country,
            String status) {

        this.hospitalId = hospitalId;
        this.name = name;
        this.registrationNumber = registrationNumber;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.state = state;
        this.country = country;
        this.status = status;
    }

    public Long getHospitalId() { return hospitalId; }
    public String getName() { return name; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getCountry() { return country; }
    public String getStatus() { return status; }
}
