
package com.medicore.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "hospitals", uniqueConstraints = {
        @UniqueConstraint(name = "uk_hospital_registration_number", columnNames = "registration_number")
})
public class Hospital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "applicant_user_id")
    private User applicant;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "registration_number", nullable = false, length = 100)
    private String registrationNumber;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(nullable = false, length = 100)
    private String country;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Hospital() {
        // Required by JPA
    }

    public Hospital(
            String name,
            String registrationNumber,
            String email,
            String phone,
            String address,
            String city,
            String state,
            String country,
            User applicant) {

        this.name = name;
        this.registrationNumber = registrationNumber;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.state = state;
        this.country = country;
        this.applicant = applicant;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public String getCountry() {
        return country;
    }

    public String getStatus() {
        return status;
    }

    public User getApplicant() {
    return applicant;
}

    public void approve() {
        if (!"PENDING".equals(this.status)) {
            throw new IllegalStateException(
                    "Only pending hospitals can be approved");
        }

        this.status = "ACTIVE";
    }

    public void reject() {
        if (!"PENDING".equals(this.status)) {
            throw new IllegalStateException(
                    "Only pending hospitals can be rejected");
        }

        this.status = "REJECTED";
    }

}
