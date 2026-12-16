package com.jsebastiant.appointments.doctor;

import com.jsebastiant.appointments.common.NotFoundException;
import com.jsebastiant.appointments.doctor.DoctorDtos.CreateDoctorRequest;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorService {

    private final DoctorRepository doctors;

    public DoctorService(DoctorRepository doctors) {
        this.doctors = doctors;
    }

    @Transactional
    public Doctor create(CreateDoctorRequest request) {
        return doctors.save(new Doctor(request.fullName(), request.specialty()));
    }

    @Transactional(readOnly = true)
    public Doctor get(Long id) {
        return doctors.findById(id).orElseThrow(() -> new NotFoundException("Doctor", id));
    }

    @Transactional(readOnly = true)
    public List<Doctor> list(String specialty) {
        if (specialty == null || specialty.isBlank()) {
            return doctors.findAll(Sort.by("fullName"));
        }
        return doctors.findBySpecialtyIgnoreCaseOrderByFullName(specialty);
    }
}
