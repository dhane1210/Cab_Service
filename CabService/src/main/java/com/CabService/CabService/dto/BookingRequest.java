package com.CabService.CabService.dto;

import lombok.Data;

@Data
public class BookingRequest {
    private String startLocation;
    private Double pickupLatitude;
    private Double pickupLongitude;
    private String endLocation;
    private double distance;
    private double waitingTime;
    private int driverId;  
}
