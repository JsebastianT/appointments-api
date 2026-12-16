package com.jsebastiant.appointments.doctor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class DoctorDtos {

    private DoctorDtos() {}

    public record CreateDoctorRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 80) String specialty) {}

    public record DoctorResponse(Long id, String fullName, String specialty) {

        static DoctorResponse from(Doctor doctor) {
            return new DoctorResponse(doctor.getId(), doctor.getFullName(), doctor.getSpecialty());
        }
    }
}
