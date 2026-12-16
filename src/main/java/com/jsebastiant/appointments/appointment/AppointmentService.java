package com.jsebastiant.appointments.appointment;

import com.jsebastiant.appointments.appointment.AppointmentDtos.BookAppointmentRequest;
import com.jsebastiant.appointments.common.BusinessRuleException;
import com.jsebastiant.appointments.common.ConflictException;
import com.jsebastiant.appointments.common.NotFoundException;
import com.jsebastiant.appointments.doctor.Doctor;
import com.jsebastiant.appointments.doctor.DoctorService;
import com.jsebastiant.appointments.patient.Patient;
import com.jsebastiant.appointments.patient.PatientService;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    static final LocalTime OPENS_AT = LocalTime.of(8, 0);
    static final LocalTime CLOSES_AT = LocalTime.of(18, 0);
    static final int SLOT_MINUTES = 30;
    static final int DURATION_STEP_MINUTES = 15;

    private final AppointmentRepository appointments;
    private final PatientService patients;
    private final DoctorService doctors;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, PatientService patients,
                              DoctorService doctors, Clock clock) {
        this.appointments = appointments;
        this.patients = patients;
        this.doctors = doctors;
        this.clock = clock;
    }

    @Transactional
    public Appointment book(BookAppointmentRequest request) {
        Patient patient = patients.get(request.patientId());
        Doctor doctor = doctors.get(request.doctorId());
        LocalDateTime start = request.startTime();
        LocalDateTime end = start.plusMinutes(request.durationMinutes());

        validateSchedule(start, end, request.durationMinutes());

        if (appointments.doctorHasOverlap(doctor.getId(), AppointmentStatus.SCHEDULED, start, end)) {
            throw new ConflictException("The doctor already has an appointment at that time");
        }
        if (appointments.patientHasOverlap(patient.getId(), AppointmentStatus.SCHEDULED, start, end)) {
            throw new ConflictException("The patient already has an appointment at that time");
        }
        return appointments.save(new Appointment(patient, doctor, start, end, request.reason()));
    }

    @Transactional
    public Appointment cancel(Long id) {
        Appointment appointment = get(id);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException("The appointment is already cancelled");
        }
        if (!appointment.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("Past appointments cannot be cancelled");
        }
        appointment.cancel();
        return appointment;
    }

    @Transactional(readOnly = true)
    public Appointment get(Long id) {
        return appointments.findById(id).orElseThrow(() -> new NotFoundException("Appointment", id));
    }

    @Transactional(readOnly = true)
    public List<Appointment> forDoctorOn(Long doctorId, LocalDate date) {
        doctors.get(doctorId);
        return appointments.findForDoctor(doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }

    @Transactional(readOnly = true)
    public List<Appointment> forPatient(Long patientId) {
        patients.get(patientId);
        return appointments.findForPatient(patientId);
    }

    /** Free 30-minute slots for a doctor on a given day, skipping past times and booked periods. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> freeSlots(Long doctorId, LocalDate date) {
        if (isWeekend(date)) {
            return List.of();
        }
        List<Appointment> booked = forDoctorOn(doctorId, date).stream()
                .filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED)
                .toList();
        LocalDateTime now = LocalDateTime.now(clock);
        List<LocalDateTime> free = new ArrayList<>();
        for (LocalTime t = OPENS_AT; t.isBefore(CLOSES_AT); t = t.plusMinutes(SLOT_MINUTES)) {
            LocalDateTime slotStart = date.atTime(t);
            LocalDateTime slotEnd = slotStart.plusMinutes(SLOT_MINUTES);
            boolean taken = booked.stream()
                    .anyMatch(a -> a.getStartTime().isBefore(slotEnd) && a.getEndTime().isAfter(slotStart));
            if (slotStart.isAfter(now) && !taken) {
                free.add(slotStart);
            }
        }
        return free;
    }

    private void validateSchedule(LocalDateTime start, LocalDateTime end, int durationMinutes) {
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("Appointments must be booked in the future");
        }
        if (durationMinutes % DURATION_STEP_MINUTES != 0) {
            throw new BusinessRuleException("Duration must be a multiple of " + DURATION_STEP_MINUTES + " minutes");
        }
        if (isWeekend(start.toLocalDate())) {
            throw new BusinessRuleException("The clinic is closed on weekends");
        }
        if (start.toLocalTime().isBefore(OPENS_AT) || end.toLocalTime().isAfter(CLOSES_AT)
                || !end.toLocalDate().equals(start.toLocalDate())) {
            throw new BusinessRuleException("Appointments must be between " + OPENS_AT + " and " + CLOSES_AT);
        }
    }

    private static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}
