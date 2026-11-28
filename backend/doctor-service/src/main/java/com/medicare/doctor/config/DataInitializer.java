package com.medicare.doctor.config;

import com.medicare.doctor.model.Doctor;
import com.medicare.doctor.model.DoctorSlot;
import com.medicare.doctor.repository.DoctorRepository;
import com.medicare.doctor.repository.DoctorSlotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Configuration
public class DataInitializer {

    // Sample data, only inserted when the database is empty
    @Bean
    public CommandLineRunner seedDoctors(DoctorRepository doctorRepository, DoctorSlotRepository slotRepository) {
        return args -> {
            if (doctorRepository.count() > 0) {
                return;
            }
            Doctor d1 = doctorRepository.save(
                    new Doctor("Dr. Anita Sharma", "Cardiology", "MediCare Central Hospital", new BigDecimal("800"), 12));
            Doctor d2 = doctorRepository.save(
                    new Doctor("Dr. Rahul Verma", "Dermatology", "MediCare City Clinic", new BigDecimal("500"), 8));
            Doctor d3 = doctorRepository.save(
                    new Doctor("Dr. Meena Iyer", "Pediatrics", "MediCare Central Hospital", new BigDecimal("600"), 15));

            LocalDate tomorrow = LocalDate.now().plusDays(1);
            for (Doctor d : new Doctor[]{d1, d2, d3}) {
                slotRepository.save(new DoctorSlot(d.getId(), tomorrow, LocalTime.of(9, 0), LocalTime.of(9, 30)));
                slotRepository.save(new DoctorSlot(d.getId(), tomorrow, LocalTime.of(9, 30), LocalTime.of(10, 0)));
                slotRepository.save(new DoctorSlot(d.getId(), tomorrow, LocalTime.of(10, 0), LocalTime.of(10, 30)));
            }
        };
    }
}
