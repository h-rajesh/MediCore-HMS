
package com.medicore.backend.repository;

import com.medicore.backend.entity.PlatformRole;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PlatformRoleRepository
        extends JpaRepository<PlatformRole, Long> {

    Optional<PlatformRole> findByName(String name);

    boolean existsByName(String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT pr
            FROM PlatformRole pr
            WHERE pr.name = :name
            """)
    Optional<PlatformRole> findByNameForUpdate(
            @Param("name") String name
    );
}
