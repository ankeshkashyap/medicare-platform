package com.medicare.doctor.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public class SlotRequest {

    @NotNull(message = "slotDate is required (yyyy-MM-dd)")
    private LocalDate slotDate;

    @NotNull(message = "startTime is required (HH:mm)")
    private LocalTime startTime;

    @NotNull(message = "endTime is required (HH:mm)")
    private LocalTime endTime;

    public LocalDate getSlotDate() {
        return slotDate;
    }

    public void setSlotDate(LocalDate slotDate) {
        this.slotDate = slotDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }
}
