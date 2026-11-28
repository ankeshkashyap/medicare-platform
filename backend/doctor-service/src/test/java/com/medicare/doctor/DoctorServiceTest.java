package com.medicare.doctor;

import com.medicare.doctor.dto.SlotRequest;
import com.medicare.doctor.exception.ApiException;
import com.medicare.doctor.model.DoctorSlot;
import com.medicare.doctor.repository.DoctorRepository;
import com.medicare.doctor.repository.DoctorSlotRepository;
import com.medicare.doctor.service.DoctorService;
import com.medicare.doctor.model.Doctor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DoctorSlotRepository slotRepository;

    @InjectMocks
    private DoctorService doctorService;

    private DoctorSlot freeSlot() {
        DoctorSlot slot = new DoctorSlot(10L, LocalDate.now().plusDays(1), LocalTime.of(9, 0), LocalTime.of(9, 30));
        slot.setId(1L);
        return slot;
    }

    @Test
    void bookSlotMarksSlotAsBooked() {
        when(slotRepository.findById(1L)).thenReturn(Optional.of(freeSlot()));
        when(slotRepository.save(any(DoctorSlot.class))).thenAnswer(inv -> inv.getArgument(0));

        DoctorSlot result = doctorService.bookSlot(10L, 1L);

        assertTrue(result.isBooked());
    }

    @Test
    void bookingAnAlreadyBookedSlotFailsWithConflict() {
        DoctorSlot slot = freeSlot();
        slot.setBooked(true);
        when(slotRepository.findById(1L)).thenReturn(Optional.of(slot));

        ApiException ex = assertThrows(ApiException.class, () -> doctorService.bookSlot(10L, 1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(slotRepository, never()).save(any(DoctorSlot.class));
    }

    @Test
    void slotOfAnotherDoctorIsNotFound() {
        when(slotRepository.findById(1L)).thenReturn(Optional.of(freeSlot()));

        ApiException ex = assertThrows(ApiException.class, () -> doctorService.bookSlot(99L, 1L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void releaseSlotMakesItAvailableAgain() {
        DoctorSlot slot = freeSlot();
        slot.setBooked(true);
        when(slotRepository.findById(1L)).thenReturn(Optional.of(slot));
        when(slotRepository.save(any(DoctorSlot.class))).thenAnswer(inv -> inv.getArgument(0));

        DoctorSlot result = doctorService.releaseSlot(10L, 1L);

        assertFalse(result.isBooked());
    }

    @Test
    void overlappingSlotIsRejected() {
        when(doctorRepository.findById(10L)).thenReturn(Optional.of(new Doctor()));
        when(slotRepository.existsOverlap(any(), any(), any(), any())).thenReturn(true);

        SlotRequest request = new SlotRequest();
        request.setSlotDate(LocalDate.now().plusDays(2));
        request.setStartTime(LocalTime.of(9, 0));
        request.setEndTime(LocalTime.of(9, 30));

        ApiException ex = assertThrows(ApiException.class, () -> doctorService.addSlot(10L, request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void endTimeBeforeStartTimeIsRejected() {
        when(doctorRepository.findById(10L)).thenReturn(Optional.of(new Doctor()));

        SlotRequest request = new SlotRequest();
        request.setSlotDate(LocalDate.now().plusDays(2));
        request.setStartTime(LocalTime.of(10, 0));
        request.setEndTime(LocalTime.of(9, 0));

        ApiException ex = assertThrows(ApiException.class, () -> doctorService.addSlot(10L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
