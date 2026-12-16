package com.jsebastiant.appointments.appointment;

import com.jsebastiant.appointments.appointment.AppointmentDtos.AppointmentResponse;
import com.jsebastiant.appointments.appointment.AppointmentDtos.AvailabilityResponse;
import com.jsebastiant.appointments.appointment.AppointmentDtos.BookAppointmentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Appointments")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping("/api/appointments")
    @Operation(summary = "Book an appointment", description =
            "Weekdays 08:00-18:00, in 15-minute steps. Returns 409 if the doctor or patient is already booked.")
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody BookAppointmentRequest request) {
        AppointmentResponse body = AppointmentResponse.from(service.book(request));
        return ResponseEntity.created(URI.create("/api/appointments/" + body.id())).body(body);
    }

    @GetMapping("/api/appointments/{id}")
    @Operation(summary = "Get an appointment")
    public AppointmentResponse get(@PathVariable Long id) {
        return AppointmentResponse.from(service.get(id));
    }

    @PatchMapping("/api/appointments/{id}/cancel")
    @Operation(summary = "Cancel an upcoming appointment")
    public AppointmentResponse cancel(@PathVariable Long id) {
        return AppointmentResponse.from(service.cancel(id));
    }

    @GetMapping("/api/doctors/{doctorId}/appointments")
    @Operation(summary = "A doctor's agenda for one day")
    public List<AppointmentResponse> doctorAgenda(
            @PathVariable Long doctorId, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.forDoctorOn(doctorId, date).stream().map(AppointmentResponse::from).toList();
    }

    @GetMapping("/api/doctors/{doctorId}/availability")
    @Operation(summary = "Free 30-minute slots for a doctor on one day")
    public AvailabilityResponse availability(
            @PathVariable Long doctorId, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return new AvailabilityResponse(doctorId, date, service.freeSlots(doctorId, date));
    }

    @GetMapping("/api/patients/{patientId}/appointments")
    @Operation(summary = "All appointments for a patient")
    public List<AppointmentResponse> patientAppointments(@PathVariable Long patientId) {
        return service.forPatient(patientId).stream().map(AppointmentResponse::from).toList();
    }
}
