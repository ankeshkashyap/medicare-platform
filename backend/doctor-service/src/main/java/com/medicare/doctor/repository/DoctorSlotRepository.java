package com.medicare.doctor.repository;

import com.medicare.doctor.model.DoctorSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface DoctorSlotRepository extends JpaRepository<DoctorSlot, Long> {

    List<DoctorSlot> findByDoctorIdOrderBySlotDateAscStartTimeAsc(Long doctorId);

    void deleteByDoctorId(Long doctorId);

    // true when the doctor already has a slot on that date that overlaps the given time range
    @Query("select count(s) > 0 from DoctorSlot s "
            + "where s.doctorId = :doctorId and s.slotDate = :date "
            + "and s.startTime < :endTime and s.endTime > :startTime")
    boolean existsOverlap(@Param("doctorId") Long doctorId,
                          @Param("date") LocalDate date,
                          @Param("startTime") LocalTime startTime,
                          @Param("endTime") LocalTime endTime);
}
