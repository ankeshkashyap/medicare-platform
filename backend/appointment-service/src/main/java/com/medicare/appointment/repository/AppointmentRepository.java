package com.medicare.appointment.repository;

import com.medicare.appointment.model.Appointment;
import com.medicare.appointment.model.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientNameIgnoreCaseOrderByAppointmentDateAscStartTimeAsc(String patientName);

    List<Appointment> findByDoctorIdOrderByAppointmentDateAscStartTimeAsc(Long doctorId);

    List<Appointment> findByBookedByOrderByAppointmentDateAscStartTimeAsc(String bookedBy);

    // does this patient already have a BOOKED appointment at the same date and time?
    boolean existsByPatientNameIgnoreCaseAndAppointmentDateAndStartTimeAndStatus(
            String patientName, LocalDate appointmentDate, LocalTime startTime, AppointmentStatus status);
}
