package com.jsebastiant.appointments.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PatientDtos {

    private PatientDtos() {}

    public record CreatePatientRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @Pattern(regexp = "^[+0-9 ()-]{7,30}$", message = "must be a valid phone number") String phone) {}

    public record PatientResponse(Long id, String fullName, String email, String phone) {

        static PatientResponse from(Patient patient) {
            return new PatientResponse(
                    patient.getId(), patient.getFullName(), patient.getEmail(), patient.getPhone());
        }
    }
}
