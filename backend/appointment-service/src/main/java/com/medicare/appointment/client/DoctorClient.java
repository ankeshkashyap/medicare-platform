package com.medicare.appointment.client;

import com.medicare.appointment.dto.DoctorDto;
import com.medicare.appointment.dto.SlotDto;
import com.medicare.appointment.exception.ApiException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Calls doctor-service through Eureka + the load balancer.
 * "doctor-service" is the spring.application.name it registered with, not a real host name.
 */
@Component
public class DoctorClient {

    private static final String BASE_URL = "http://doctor-service/doctors";

    private final RestTemplate restTemplate;

    public DoctorClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public DoctorDto getDoctor(Long doctorId) {
        try {
            return restTemplate.getForObject(BASE_URL + "/" + doctorId, DoctorDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Doctor " + doctorId + " not found");
        } catch (HttpStatusCodeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Doctor service error: " + e.getStatusText());
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Doctor service is not reachable");
        }
    }

    public SlotDto bookSlot(Long doctorId, Long slotId) {
        try {
            return restTemplate.exchange(BASE_URL + "/" + doctorId + "/slots/" + slotId + "/book",
                    HttpMethod.PUT, HttpEntity.EMPTY, SlotDto.class).getBody();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Slot " + slotId + " not found for doctor " + doctorId);
        } catch (HttpClientErrorException.Conflict e) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot is already booked, please choose another slot");
        } catch (HttpStatusCodeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Doctor service error: " + e.getStatusText());
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Doctor service is not reachable");
        }
    }

    public void releaseSlot(Long doctorId, Long slotId) {
        try {
            restTemplate.exchange(BASE_URL + "/" + doctorId + "/slots/" + slotId + "/release",
                    HttpMethod.PUT, HttpEntity.EMPTY, SlotDto.class);
        } catch (HttpStatusCodeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not release slot: " + e.getStatusText());
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Doctor service is not reachable");
        }
    }
}
