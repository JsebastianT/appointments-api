package com.jsebastiant.appointments.appointment;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AppointmentDtos {

    private AppointmentDtos() {}

    public record BookAppointmentRequest(
            @NotNull Long patientId,
            @NotNull Long doctorId,
            @NotNull @Future LocalDateTime startTime,
            @Min(15) @Max(120) int durationMinutes,
            @Size(max = 255) String reason) {}

    public record AppointmentResponse(
            Long id,
            Long patientId,
            String patientName,
            Long doctorId,
            String doctorName,
            String specialty,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String reason,
            AppointmentStatus status) {

        static AppointmentResponse from(Appointment a) {
            return new AppointmentResponse(
                    a.getId(),
                    a.getPatient().getId(),
                    a.getPatient().getFullName(),
                    a.getDoctor().getId(),
                    a.getDoctor().getFullName(),
                    a.getDoctor().getSpecialty(),
                    a.getStartTime(),
                    a.getEndTime(),
                    a.getReason(),
                    a.getStatus());
        }
    }

    public record AvailabilityResponse(Long doctorId, LocalDate date, List<LocalDateTime> freeSlots) {}
}
