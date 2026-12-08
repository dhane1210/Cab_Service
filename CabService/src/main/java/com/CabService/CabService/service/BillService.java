package com.CabService.CabService.service;

import com.CabService.CabService.model.Bill;
import com.CabService.CabService.repo.BillRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BillService {

    @Autowired
    private BillRepository billRepository;


    // Fetch a bill by booking ID
    public Bill getBillByBookingId(int bookingId) {
        return billRepository.findByBooking_BookingId(bookingId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Bill not found"));
    }

}
