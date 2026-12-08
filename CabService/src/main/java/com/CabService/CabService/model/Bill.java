package com.CabService.CabService.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Bill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int billId;

    @OneToOne
    @JoinColumn(name = "booking_id", nullable = false)
    @JsonBackReference
    private Booking booking;

    @jakarta.persistence.Column(precision = 19, scale = 2)
    private java.math.BigDecimal baseFare;
    @jakarta.persistence.Column(precision = 19, scale = 2)
    private java.math.BigDecimal waitingTimeCharge;
    @jakarta.persistence.Column(precision = 19, scale = 2)
    private java.math.BigDecimal taxes;
    @jakarta.persistence.Column(precision = 19, scale = 2)
    private java.math.BigDecimal discount;
    @jakarta.persistence.Column(precision = 19, scale = 2)
    private java.math.BigDecimal totalAmount;

    public Bill(Booking booking, java.math.BigDecimal baseFare, java.math.BigDecimal waitingTimeCharge, java.math.BigDecimal taxes, java.math.BigDecimal discount, java.math.BigDecimal totalAmount) {
        this.booking = booking;
        this.baseFare = baseFare;
        this.waitingTimeCharge = waitingTimeCharge;
        this.taxes = taxes;
        this.discount = discount;
        this.totalAmount = totalAmount;
    }


}