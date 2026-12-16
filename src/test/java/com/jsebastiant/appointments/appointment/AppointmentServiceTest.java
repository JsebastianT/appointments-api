package com.jsebastiant.appointments.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jsebastiant.appointments.FixedClockConfig;
import com.jsebastiant.appointments.appointment.AppointmentDtos.BookAppointmentRequest;
import com.jsebastiant.appointments.common.BusinessRuleException;
import com.jsebastiant.appointments.common.ConflictException;
import com.jsebastiant.appointments.doctor.Doctor;
import com.jsebastiant.appointments.doctor.DoctorService;
import com.jsebastiant.appointments.patient.Patient;
import com.jsebastiant.appointments.patient.PatientService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentServiceTest {

    private static final LocalDateTime TUESDAY_10AM = LocalDateTime.of(2030, 1, 15, 10, 0);

    @Mock AppointmentRepository appointments;
    @Mock PatientService patients;
    @Mock DoctorService doctors;

    private AppointmentService service;
    private Patient patient;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(appointments, patients, doctors, FixedClockConfig.fixedClock());
        patient = new Patient("Ana Gomez", "ana@example.com", "+1 813 555 0100");
        doctor = new Doctor("Dr. Laura Mendez", "General Medicine");
        ReflectionTestUtils.setField(patient, "id", 1L);
        ReflectionTestUtils.setField(doctor, "id", 2L);
        when(patients.get(1L)).thenReturn(patient);
        when(doctors.get(2L)).thenReturn(doctor);
        when(appointments.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static BookAppointmentRequest request(LocalDateTime start, int minutes) {
        return new BookAppointmentRequest(1L, 2L, start, minutes, "Checkup");
    }

    @Test
    void booksAValidAppointment() {
        Appointment booked = service.book(request(TUESDAY_10AM, 30));

        assertThat(booked.getEndTime()).isEqualTo(TUESDAY_10AM.plusMinutes(30));
        assertThat(booked.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
    }

    @Test
    void rejectsAppointmentsInThePast() {
        assertThatThrownBy(() -> service.book(request(FixedClockConfig.NOW.minusHours(1), 30)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("future");
    }

    @Test
    void rejectsAppointmentsOutsideClinicHours() {
        assertThatThrownBy(() -> service.book(request(TUESDAY_10AM.withHour(17).withMinute(45), 30)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("between");
    }

    @Test
    void rejectsWeekendAppointments() {
        LocalDateTime saturday = LocalDateTime.of(2030, 1, 19, 10, 0);

        assertThatThrownBy(() -> service.book(request(saturday, 30)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("weekends");
    }

    @Test
    void rejectsDurationsThatAreNotQuarterHours() {
        assertThatThrownBy(() -> service.book(request(TUESDAY_10AM, 20)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsDoubleBookingTheDoctor() {
        when(appointments.doctorHasOverlap(eq(2L), eq(AppointmentStatus.SCHEDULED), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.book(request(TUESDAY_10AM, 30)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("doctor");
        verify(appointments, never()).save(any());
    }

    @Test
    void rejectsDoubleBookingThePatient() {
        when(appointments.patientHasOverlap(eq(1L), eq(AppointmentStatus.SCHEDULED), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.book(request(TUESDAY_10AM, 30)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("patient");
    }

    @Test
    void freeSlotsSkipBookedTimes() {
        Appointment existing = new Appointment(patient, doctor, TUESDAY_10AM, TUESDAY_10AM.plusMinutes(60), null);
        when(appointments.findForDoctor(anyLong(), any(), any())).thenReturn(List.of(existing));

        List<LocalDateTime> slots = service.freeSlots(2L, LocalDate.of(2030, 1, 15));

        assertThat(slots).hasSize(18)
                .doesNotContain(TUESDAY_10AM, TUESDAY_10AM.plusMinutes(30))
                .contains(TUESDAY_10AM.plusMinutes(60));
    }

    @Test
    void cancelledAppointmentsCannotBeCancelledAgain() {
        Appointment existing = new Appointment(patient, doctor, TUESDAY_10AM, TUESDAY_10AM.plusMinutes(30), null);
        existing.cancel();
        when(appointments.findById(5L)).thenReturn(java.util.Optional.of(existing));

        assertThatThrownBy(() -> service.cancel(5L)).isInstanceOf(BusinessRuleException.class);
    }
}
