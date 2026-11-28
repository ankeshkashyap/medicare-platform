package com.medicare.billing.service;

import com.medicare.billing.dto.InvoiceRequest;
import com.medicare.billing.exception.ApiException;
import com.medicare.billing.model.Invoice;
import com.medicare.billing.model.InvoiceStatus;
import com.medicare.billing.repository.InvoiceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final BigDecimal serviceCharge;
    private final BigDecimal taxPercent;

    public BillingService(InvoiceRepository invoiceRepository,
                          @Value("${billing.service-charge}") BigDecimal serviceCharge,
                          @Value("${billing.tax-percent}") BigDecimal taxPercent) {
        this.invoiceRepository = invoiceRepository;
        this.serviceCharge = serviceCharge;
        this.taxPercent = taxPercent;
    }

    /**
     * total = (consultationFee + serviceCharge) + tax on that amount.
     * Calling it again for the same appointment returns the invoice that already exists.
     */
    public Invoice createInvoice(InvoiceRequest request) {
        Optional<Invoice> existing = invoiceRepository.findByAppointmentId(request.getAppointmentId());
        if (existing.isPresent()) {
            return existing.get();
        }

        BigDecimal fee = request.getConsultationFee().setScale(2, RoundingMode.HALF_UP);
        BigDecimal charge = serviceCharge.setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = fee.add(charge);
        BigDecimal tax = subtotal.multiply(taxPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax);

        Invoice invoice = new Invoice();
        invoice.setAppointmentId(request.getAppointmentId());
        invoice.setPatientName(request.getPatientName());
        invoice.setDoctorId(request.getDoctorId());
        invoice.setDoctorName(request.getDoctorName());
        invoice.setConsultationFee(fee);
        invoice.setServiceCharge(charge);
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(total);
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setCreatedAt(LocalDateTime.now());
        return invoiceRepository.save(invoice);
    }

    public List<Invoice> findAll(String patientName) {
        if (patientName == null || patientName.isBlank()) {
            return invoiceRepository.findAll();
        }
        return invoiceRepository.findByPatientNameIgnoreCase(patientName.trim());
    }

    public Invoice getById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice " + id + " not found"));
    }

    public Invoice getByAppointmentId(Long appointmentId) {
        return invoiceRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No invoice for appointment " + appointmentId));
    }

    public Invoice markPaid(Long id) {
        Invoice invoice = getById(id);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "Invoice is already paid");
        }
        invoice.setStatus(InvoiceStatus.PAID);
        return invoiceRepository.save(invoice);
    }
}
