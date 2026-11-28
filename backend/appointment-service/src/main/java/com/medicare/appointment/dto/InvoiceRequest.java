package com.medicare.appointment.dto;

import java.math.BigDecimal;

// sent to billing-service
public class InvoiceRequest {

    private Long appointmentId;
    private String patientName;
    private Long doctorId;
    private String doctorName;
    private BigDecimal consultationFee;

    public InvoiceRequest() {
    }

    public InvoiceRequest(Long appointmentId, String patientName, Long doctorId, String doctorName,
                          BigDecimal consultationFee) {
        this.appointmentId = appointmentId;
        this.patientName = patientName;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.consultationFee = consultationFee;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
    }
}
