package com.jsebastiant.appointments.patient;

import com.jsebastiant.appointments.patient.PatientDtos.CreatePatientRequest;
import com.jsebastiant.appointments.patient.PatientDtos.PatientResponse;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patients")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Register a patient")
    public ResponseEntity<PatientResponse> create(@Valid @RequestBody CreatePatientRequest request) {
        PatientResponse body = PatientResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/patients/" + body.id())).body(body);
    }

    @GetMapping
    @Operation(summary = "List patients")
    public List<PatientResponse> list() {
        return service.list().stream().map(PatientResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a patient")
    public PatientResponse get(@PathVariable Long id) {
        return PatientResponse.from(service.get(id));
    }
}
