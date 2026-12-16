package com.jsebastiant.appointments.doctor;

import com.jsebastiant.appointments.doctor.DoctorDtos.CreateDoctorRequest;
import com.jsebastiant.appointments.doctor.DoctorDtos.DoctorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctors")
@Tag(name = "Doctors")
public class DoctorController {

    private final DoctorService service;

    public DoctorController(DoctorService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Add a doctor")
    public ResponseEntity<DoctorResponse> create(@Valid @RequestBody CreateDoctorRequest request) {
        DoctorResponse body = DoctorResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/doctors/" + body.id())).body(body);
    }

    @GetMapping
    @Operation(summary = "List doctors, optionally filtered by specialty")
    public List<DoctorResponse> list(@RequestParam(required = false) String specialty) {
        return service.list(specialty).stream().map(DoctorResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a doctor")
    public DoctorResponse get(@PathVariable Long id) {
        return DoctorResponse.from(service.get(id));
    }
}
