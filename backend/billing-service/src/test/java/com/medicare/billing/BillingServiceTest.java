package com.medicare.billing;

import com.medicare.billing.dto.InvoiceRequest;
import com.medicare.billing.exception.ApiException;
import com.medicare.billing.model.Invoice;
import com.medicare.billing.model.InvoiceStatus;
import com.medicare.billing.repository.InvoiceRepository;
import com.medicare.billing.service.BillingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    private BillingService billingService;

    @BeforeEach
    void setUp() {
        // service charge 50, tax 5 %
        billingService = new BillingService(invoiceRepository, new BigDecimal("50"), new BigDecimal("5"));
    }

    private InvoiceRequest request(long appointmentId, String fee) {
        InvoiceRequest request = new InvoiceRequest();
        request.setAppointmentId(appointmentId);
        request.setPatientName("John");
        request.setDoctorId(1L);
        request.setDoctorName("Dr. A");
        request.setConsultationFee(new BigDecimal(fee));
        return request;
    }

    @Test
    void invoiceTotalIsFeePlusServiceChargePlusTax() {
        when(invoiceRepository.findByAppointmentId(7L)).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        Invoice invoice = billingService.createInvoice(request(7L, "500"));

        // subtotal 550.00, tax 27.50, total 577.50
        assertEquals(0, new BigDecimal("50.00").compareTo(invoice.getServiceCharge()));
        assertEquals(0, new BigDecimal("27.50").compareTo(invoice.getTaxAmount()));
        assertEquals(0, new BigDecimal("577.50").compareTo(invoice.getTotalAmount()));
        assertEquals(InvoiceStatus.PENDING, invoice.getStatus());
    }

    @Test
    void secondRequestForSameAppointmentReturnsExistingInvoice() {
        Invoice existing = new Invoice();
        existing.setAppointmentId(7L);
        when(invoiceRepository.findByAppointmentId(7L)).thenReturn(Optional.of(existing));

        Invoice result = billingService.createInvoice(request(7L, "500"));

        assertSame(existing, result);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void payingTwiceFailsWithConflict() {
        Invoice invoice = new Invoice();
        invoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        ApiException ex = assertThrows(ApiException.class, () -> billingService.markPaid(1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void markPaidChangesStatus() {
        Invoice invoice = new Invoice();
        invoice.setStatus(InvoiceStatus.PENDING);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        Invoice result = billingService.markPaid(1L);

        assertEquals(InvoiceStatus.PAID, result.getStatus());
    }
}
