package com.jsebastiant.appointments.appointment;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("""
            select case when count(a) > 0 then true else false end from Appointment a
            where a.doctor.id = :doctorId and a.status = :status
              and a.startTime < :end and a.endTime > :start
            """)
    boolean doctorHasOverlap(@Param("doctorId") Long doctorId, @Param("status") AppointmentStatus status,
                             @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select case when count(a) > 0 then true else false end from Appointment a
            where a.patient.id = :patientId and a.status = :status
              and a.startTime < :end and a.endTime > :start
            """)
    boolean patientHasOverlap(@Param("patientId") Long patientId, @Param("status") AppointmentStatus status,
                              @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select a from Appointment a join fetch a.patient join fetch a.doctor
            where a.doctor.id = :doctorId and a.startTime >= :from and a.startTime < :to
            order by a.startTime
            """)
    List<Appointment> findForDoctor(@Param("doctorId") Long doctorId,
                                    @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select a from Appointment a join fetch a.patient join fetch a.doctor
            where a.patient.id = :patientId
            order by a.startTime
            """)
    List<Appointment> findForPatient(@Param("patientId") Long patientId);
}
