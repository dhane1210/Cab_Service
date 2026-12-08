package com.CabService.CabService.controller;

import com.CabService.CabService.dto.BookingRequest;
import com.CabService.CabService.model.Bill;
import com.CabService.CabService.model.Booking;
import com.CabService.CabService.service.CustomerService;
import com.CabService.CabService.service.RoutingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RequestMapping("/customer")
public class CustomerController {

    @Autowired
    private CustomerService customerService;


    public record RouteRequest(RoutingService.Point pickup, RoutingService.Point dropoff) {}

    @PostMapping("/route-quote")
    public CustomerService.RouteQuote routeQuote(@RequestBody RouteRequest request) {
        return customerService.quote(request.pickup(), request.dropoff());
    }

    @GetMapping("/available-drivers")
    public List<CustomerService.AvailableDriver> availableDrivers() {
        return customerService.getAvailableDrivers();
    }

    @DeleteMapping("/delete-booking/{bookingId}")
    public ResponseEntity<?> deleteBooking(@PathVariable int bookingId) {
        customerService.deleteBooking(bookingId);
        return ResponseEntity.ok("Booking cancelled successfully");
    }

    @PostMapping("/add-booking")
    public ResponseEntity<String> addBooking(@RequestBody BookingRequest bookingRequest) {
        return ResponseEntity.ok(customerService.addBooking(bookingRequest));
    }

    @GetMapping("/view-bookings/{customerId}")
    public List<Booking> viewBookings(@PathVariable int customerId) {
        return customerService.getBookingsByCustomer(customerId);
    }

    @PutMapping("/finalize-booking/{bookingId}")
    public String finalizeBooking(@PathVariable int bookingId) {
        return customerService.finalizeBooking(bookingId);
    }

    @GetMapping("/view-bill/{bookingId}")
    public Bill viewBill(@PathVariable int bookingId) {
        return customerService.getBill(bookingId);
    }


}
