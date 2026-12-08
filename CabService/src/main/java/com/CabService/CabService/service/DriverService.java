package com.CabService.CabService.service;

import com.CabService.CabService.model.Booking;
import com.CabService.CabService.model.Driver;
import com.CabService.CabService.repo.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.CabService.CabService.model.BookingStatus.*;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class DriverService {
    private final CustomerService customerService;
    private final BookingRepository bookingRepository;

    @Transactional
    public String verifyCustomer(int driverId, int customerId) {
        Booking assigned = getAssignedTrip(driverId);
        Booking booking = bookingRepository.lockById(assigned.getBookingId()).orElseThrow();
        if (booking.getCustomer().getCustomerId() != customerId) {
            throw new ResponseStatusException(FORBIDDEN, "Customer is not assigned to this trip");
        }
        if (booking.getStatus() != ACCEPTED) {
            throw new ResponseStatusException(CONFLICT, "Only accepted bookings can be verified");
        }
        booking.setStatus(VERIFIED);
        return "Customer verified successfully";
    }

    public Booking getAssignedTrip(int driverId) {
        Driver driver = customerService.currentCustomer().getDriver();
        if (driver == null || driver.getDriverId() != driverId) {
            throw new ResponseStatusException(FORBIDDEN, "Driver is not assigned to this account");
        }
        return bookingRepository.findByAssignedDriver_DriverIdAndStatusIn(driverId, List.of(ACCEPTED, VERIFIED))
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "No assigned trip"));
    }
}
