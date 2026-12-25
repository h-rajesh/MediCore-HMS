
package com.medicore.backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
    name = "hospital_memberships",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_user_hospital_membership",
            columnNames = {"user_id", "hospital_id"}
        )
    }
)
public class HospitalMembership {

    public static final String PENDING = "PENDING";
    public static final String ACTIVE = "ACTIVE";
    public static final String REVOKED = "REVOKED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "membership_roles",
        joinColumns = @JoinColumn(name = "membership_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    @Column(nullable = false, length = 20)
    private String status = PENDING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected HospitalMembership() {
        // Required by JPA
    }

    public HospitalMembership(User user, Hospital hospital) {
        if (user == null || hospital == null) {
            throw new IllegalArgumentException(
                "User and hospital are required"
            );
        }

        this.user = user;
        this.hospital = hospital;
        this.status = PENDING;
    }

    public void addRole(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }

        if (!PENDING.equals(status)) {
            throw new IllegalStateException(
                "Roles can only be assigned to pending memberships"
            );
        }

        roles.add(role);
    }

    public void removeRole(Role role) {
        if (!PENDING.equals(status)) {
            throw new IllegalStateException(
                "Roles can only be changed on pending memberships"
            );
        }

        roles.remove(role);
    }

    public void activate() {
        if (!PENDING.equals(status)) {
            throw new IllegalStateException(
                "Only pending memberships can be activated"
            );
        }

        if (roles.isEmpty()) {
            throw new IllegalStateException(
                "A membership must have at least one role"
            );
        }

        this.status = ACTIVE;
    }

    public void revoke() {
        if (!ACTIVE.equals(status)) {
            throw new IllegalStateException(
                "Only active memberships can be revoked"
            );
        }

        this.status = REVOKED;
    }

    // Re-invitation after a previous membership was revoked.
    public void reinvite(Role newRole) {
        if (!REVOKED.equals(status)) {
            throw new IllegalStateException(
                "Only revoked memberships can be re-invited"
            );
        }

        if (newRole == null) {
            throw new IllegalArgumentException("Role is required");
        }

        this.roles.clear();
        this.roles.add(newRole);
        this.status = PENDING;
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

    public User getUser() {
        return user;
    }

    public Hospital getHospital() {
        return hospital;
    }

    public Set<Role> getRoles() {
        return roles;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
