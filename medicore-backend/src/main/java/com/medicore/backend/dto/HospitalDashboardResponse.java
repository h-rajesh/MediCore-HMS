
package com.medicore.backend.dto;

public class HospitalDashboardResponse {

    private Long hospitalId;
    private String hospitalName;
    private String hospitalStatus;
    private long totalMembers;
    private long activeMembers;
    private long pendingMembers;

    public HospitalDashboardResponse(
            Long hospitalId,
            String hospitalName,
            String hospitalStatus,
            long totalMembers,
            long activeMembers,
            long pendingMembers) {

        this.hospitalId = hospitalId;
        this.hospitalName = hospitalName;
        this.hospitalStatus = hospitalStatus;
        this.totalMembers = totalMembers;
        this.activeMembers = activeMembers;
        this.pendingMembers = pendingMembers;
    }

    public Long getHospitalId() {
        return hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public String getHospitalStatus() {
        return hospitalStatus;
    }

    public long getTotalMembers() {
        return totalMembers;
    }

    public long getActiveMembers() {
        return activeMembers;
    }

    public long getPendingMembers() {
        return pendingMembers;
    }
}
