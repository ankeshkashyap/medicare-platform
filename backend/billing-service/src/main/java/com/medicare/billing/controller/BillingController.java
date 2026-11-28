package com.medicare.billing.controller;

import com.medicare.billing.dto.InvoiceRequest;
import com.medicare.billing.model.Invoice;
import com.medicare.billing.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/billing/invoices")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    // called by appointment-service when a consultation is completed
    @PostMapping
    public ResponseEntity<Invoice> create(@Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.createInvoice(request));
    }

    @GetMapping
    public List<Invoice> list(@RequestParam(required = false) String patientName) {
        return billingService.findAll(patientName);
    }

    @GetMapping("/{id}")
    public Invoice get(@PathVariable Long id) {
        return billingService.getById(id);
    }

    @GetMapping("/appointment/{appointmentId}")
    public Invoice getByAppointment(@PathVariable Long appointmentId) {
        return billingService.getByAppointmentId(appointmentId);
    }

    @PutMapping("/{id}/pay")
    public Invoice pay(@PathVariable Long id) {
        return billingService.markPaid(id);
    }
}
