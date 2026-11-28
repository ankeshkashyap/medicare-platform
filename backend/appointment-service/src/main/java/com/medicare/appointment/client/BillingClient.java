package com.medicare.appointment.client;

import com.medicare.appointment.dto.InvoiceDto;
import com.medicare.appointment.dto.InvoiceRequest;
import com.medicare.appointment.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Calls billing-service through Eureka + the load balancer.
 */
@Component
public class BillingClient {

    private static final String BASE_URL = "http://billing-service/billing/invoices";

    private final RestTemplate restTemplate;

    public BillingClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public InvoiceDto createInvoice(InvoiceRequest request) {
        try {
            return restTemplate.postForObject(BASE_URL, request, InvoiceDto.class);
        } catch (HttpStatusCodeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Billing service error: " + e.getStatusText());
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Billing service is not reachable");
        }
    }
}
