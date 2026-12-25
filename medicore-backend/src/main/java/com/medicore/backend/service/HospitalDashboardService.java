
        package com.medicore.backend.service;

        import com.medicore.backend.dto.HospitalDashboardResponse;
        import com.medicore.backend.entity.Hospital;
        import com.medicore.backend.repository.HospitalMembershipRepository;
        import com.medicore.backend.repository.HospitalRepository;

        import org.springframework.stereotype.Service;
        import org.springframework.transaction.annotation.Transactional;

        @Service
        public class HospitalDashboardService {

        private final HospitalRepository hospitalRepository;
        private final HospitalMembershipRepository membershipRepository;
        private final HospitalMembershipService membershipService;

        public HospitalDashboardService(
                HospitalRepository hospitalRepository,
                HospitalMembershipRepository membershipRepository,
                HospitalMembershipService membershipService) {

                this.hospitalRepository = hospitalRepository;
                this.membershipRepository = membershipRepository;
                this.membershipService = membershipService;
        }

        @Transactional(readOnly = true)
        public HospitalDashboardResponse getDashboard(
                Long userId,
                Long hospitalId) {

                // Verify that the user is an active ADMIN of this hospital.
                membershipService.requireHospitalRole(
                        userId,
                        hospitalId,
                        "ADMIN");

                // Retrieve the hospital.
                Hospital hospital = hospitalRepository.findById(hospitalId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Hospital not found"));

                // Retrieve real membership statistics.
                long totalMembers =
                        membershipRepository.countByHospitalId(hospitalId);

                long activeMembers =
                        membershipRepository.countByHospitalIdAndStatus(
                                hospitalId,
                                "ACTIVE");

                long pendingMembers =
                        membershipRepository.countByHospitalIdAndStatus(
                                hospitalId,
                                "PENDING");

                return new HospitalDashboardResponse(
                        hospital.getId(),
                        hospital.getName(),
                        hospital.getStatus(),
                        totalMembers,
                        activeMembers,
                        pendingMembers);
        }
        }
