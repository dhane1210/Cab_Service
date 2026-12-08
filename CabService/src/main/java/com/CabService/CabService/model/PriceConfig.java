package com.CabService.CabService.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Data;

@Data
@Entity
public class PriceConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @jakarta.persistence.Column(precision = 19, scale = 4)
    private java.math.BigDecimal baseFare;
    @jakarta.persistence.Column(precision = 19, scale = 4, nullable = false)
    private java.math.BigDecimal pricePerKm;
    @jakarta.persistence.Column(precision = 19, scale = 4)
    private java.math.BigDecimal waitingTimeCharge;
    @jakarta.persistence.Column(precision = 19, scale = 4)
    private java.math.BigDecimal taxRate;
    @jakarta.persistence.Column(precision = 19, scale = 4)
    private java.math.BigDecimal discountRate;
}
