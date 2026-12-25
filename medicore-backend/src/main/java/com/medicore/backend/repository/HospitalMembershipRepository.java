
package com.medicore.backend.repository;

import com.medicore.backend.entity.HospitalMembership;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HospitalMembershipRepository
        extends JpaRepository<HospitalMembership, Long> {

    long countByHospitalId(Long hospitalId);

    long countByHospitalIdAndStatus(Long hospitalId, String status);

    Optional<HospitalMembership> findByUserIdAndHospitalId(
            Long userId,
            Long hospitalId
    );

    Optional<HospitalMembership> findByUserIdAndHospitalIdAndStatus(
            Long userId,
            Long hospitalId,
            String status
    );

    @EntityGraph(attributePaths = {"hospital", "roles"})
List<HospitalMembership> findAllByUserId(Long userId);

    List<HospitalMembership> findAllByUserIdAndStatus(
            Long userId,
            String status
    );

    @EntityGraph(attributePaths = {"user", "roles"})
    List<HospitalMembership> findAllByHospitalId(Long hospitalId);

    boolean existsByUserIdAndHospitalId(
            Long userId,
            Long hospitalId
    );

    boolean existsByUserIdAndHospitalIdAndStatus(
            Long userId,
            Long hospitalId,
            String status
    );

    @Query("""
        SELECT COUNT(DISTINCT m.id)
        FROM HospitalMembership m
        JOIN m.roles r
        WHERE m.hospital.id = :hospitalId
          AND m.status = 'ACTIVE'
          AND r.name = 'ADMIN'
    """)
    long countActiveAdminsByHospitalId(
            @Param("hospitalId") Long hospitalId
    );
}
