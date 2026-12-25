
package com.medicore.backend.dto;

public class HospitalRegistrationResponse {

    private Long hospitalId;
    private String hospitalName;
    private String registrationNumber;
    private String status;
    private String message;

    public HospitalRegistrationResponse(
            Long hospitalId,
            String hospitalName,
            String registrationNumber,
            String status,
            String message) {

        this.hospitalId = hospitalId;
        this.hospitalName = hospitalName;
        this.registrationNumber = registrationNumber;
        this.status = status;
        this.message = message;
    }

    public Long getHospitalId() {
        return hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
