package com.CabService.CabService.controller;

import com.CabService.CabService.service.TripTrackingService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class TripTrackingController {
    private final TripTrackingService tracking;

    @PutMapping("/driver/bookings/{bookingId}/location")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable int bookingId, @RequestBody TripTrackingService.Location location) {
        tracking.update(bookingId, location);
    }

    @GetMapping("/customer/bookings/{bookingId}/location")
    public TripTrackingService.TrackingResponse read(@PathVariable int bookingId) {
        return tracking.read(bookingId);
    }
}
