package com.jsebastiant.appointments.patient;

import com.jsebastiant.appointments.common.ConflictException;
import com.jsebastiant.appointments.common.NotFoundException;
import com.jsebastiant.appointments.patient.PatientDtos.CreatePatientRequest;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

    private final PatientRepository patients;

    public PatientService(PatientRepository patients) {
        this.patients = patients;
    }

    @Transactional
    public Patient create(CreatePatientRequest request) {
        if (patients.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("A patient with email " + request.email() + " already exists");
        }
        return patients.save(new Patient(request.fullName(), request.email().toLowerCase(), request.phone()));
    }

    @Transactional(readOnly = true)
    public Patient get(Long id) {
        return patients.findById(id).orElseThrow(() -> new NotFoundException("Patient", id));
    }

    @Transactional(readOnly = true)
    public List<Patient> list() {
        return patients.findAll(Sort.by("fullName"));
    }
}
