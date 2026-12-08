package com.CabService.CabService.service;

import com.CabService.CabService.dto.BookingRequest;
import com.CabService.CabService.model.*;
import com.CabService.CabService.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static com.CabService.CabService.model.BookingStatus.*;
import static com.CabService.CabService.model.BookingStatus.ACCEPTED;
import java.util.Optional;

@Service
public class CustomerService implements UserDetailsService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
     PriceConfigRepository priceConfigRepository;

    @Autowired
    private BillRepository billRepository;
    @Autowired
    private RoutingService routing;
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;


    @Transactional
    public String addBooking(BookingRequest bookingRequest) {
 
        if (bookingRequest.getStartLocation() == null || bookingRequest.getStartLocation().isBlank()
                || bookingRequest.getEndLocation() == null || bookingRequest.getEndLocation().isBlank()
                || bookingRequest.getStartLocation().strip().length() > 255
                || bookingRequest.getEndLocation().strip().length() > 255
                || bookingRequest.getDriverId() <= 0
                || !Double.isFinite(bookingRequest.getDistance()) || bookingRequest.getDistance() <= 0
                || !Double.isFinite(bookingRequest.getWaitingTime()) || bookingRequest.getWaitingTime() < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "Choose a driver and enter locations up to 255 characters, positive distance and nonnegative waiting time");
        }

        Double pickupLatitude = bookingRequest.getPickupLatitude();
        Double pickupLongitude = bookingRequest.getPickupLongitude();
        if ((pickupLatitude != null || pickupLongitude != null)
                && !TripTrackingService.validCoordinates(pickupLatitude, pickupLongitude)) {
            throw new ResponseStatusException(BAD_REQUEST, "Provide valid pickup latitude and longitude together");
        }

        Driver driver = driverRepository.findById(bookingRequest.getDriverId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Driver not found"));
        Customer customer = currentCustomer();
        if (!driver.isAvailable() || driver.getAssignedCar() == null) {
            throw new ResponseStatusException(CONFLICT, "Driver unavailable");
        }
        Booking booking = new Booking();
        booking.setPickupLatitude(pickupLatitude);
        booking.setPickupLongitude(pickupLongitude);
        booking.setAssignedDriver(driver);
        booking.setCustomer(customer);
        booking.setStartLocation(bookingRequest.getStartLocation().strip());
        booking.setEndLocation(bookingRequest.getEndLocation().strip());
        double distance = bookingRequest.getDistance();
        if (bookingRequest.getDropoffLatitude() != null || bookingRequest.getDropoffLongitude() != null) {
            if (pickupLatitude == null || bookingRequest.getDropoffLatitude() == null || bookingRequest.getDropoffLongitude() == null) {
                throw new ResponseStatusException(BAD_REQUEST, "Both map points are required");
            }
            distance = routing.route(new RoutingService.Point(pickupLatitude, pickupLongitude),
                    new RoutingService.Point(bookingRequest.getDropoffLatitude(), bookingRequest.getDropoffLongitude())).distanceKm();
        }
        booking.setDistance(distance);
        booking.setStatus(PENDING);
        booking.setWaitingTime(bookingRequest.getWaitingTime()); 
        bookingRepository.save(booking);
        return "Booking added successfully";
    }

    public record AvailableDriver(int driverId, String name, String carModel) {}

    public List<AvailableDriver> getAvailableDrivers() {
        return driverRepository.findBookableDrivers(List.of(ACCEPTED, VERIFIED)).stream()
                .map(driver -> new AvailableDriver(driver.getDriverId(), driver.getName(), driver.getAssignedCar().getModel()))
                .toList();
    }

    public PriceConfig getDefaultPriceConfig() {
        return priceConfigRepository.findById(1L)
                .orElseThrow(() -> new IllegalStateException("Price configuration missing"));
    }

    public record RouteQuote(double distanceKm, double durationSeconds,
                             com.fasterxml.jackson.databind.JsonNode geometry, BigDecimal estimatedFare) {}

    public RouteQuote quote(RoutingService.Point pickup, RoutingService.Point dropoff) {
        RoutingService.Route route = routing.route(pickup, dropoff);
        Bill estimate = calculateBill(null, route.distanceKm(), 0);
        return new RouteQuote(route.distanceKm(), route.durationSeconds(), route.geometry(), estimate.getTotalAmount());
    }

    private Bill calculateBill(Booking booking, double distance, double waitingTime) {
        PriceConfig price = getDefaultPriceConfig();
        BigDecimal base = money(price.getBaseFare().add(price.getPricePerKm().multiply(BigDecimal.valueOf(distance))));
        BigDecimal waiting = money(BigDecimal.valueOf(waitingTime).multiply(price.getWaitingTimeCharge()));
        BigDecimal taxes = money(base.multiply(price.getTaxRate()).movePointLeft(2));
        BigDecimal discount = money(base.multiply(price.getDiscountRate()).movePointLeft(2));
        return new Bill(booking, base, waiting, taxes, discount, base.add(waiting).add(taxes).subtract(discount));
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public String updatePriceConfig(PriceConfig priceConfig) {
        if (priceConfig.getBaseFare() == null || priceConfig.getBaseFare().signum() < 0
                || priceConfig.getWaitingTimeCharge() == null || priceConfig.getWaitingTimeCharge().signum() < 0
                || invalidRate(priceConfig.getTaxRate()) || invalidRate(priceConfig.getDiscountRate())) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid pricing configuration");
        }
        if (priceConfig.getPricePerKm() != null && priceConfig.getPricePerKm().signum() < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "Price per kilometer must be nonnegative");
        }
        PriceConfig existingConfig = getDefaultPriceConfig();
        if (priceConfig.getPricePerKm() != null) {
            existingConfig.setPricePerKm(priceConfig.getPricePerKm());
        }
        existingConfig.setBaseFare(priceConfig.getBaseFare());
        existingConfig.setWaitingTimeCharge(priceConfig.getWaitingTimeCharge());
        existingConfig.setTaxRate(priceConfig.getTaxRate());
        existingConfig.setDiscountRate(priceConfig.getDiscountRate());
        priceConfigRepository.save(existingConfig);
        return "Price configuration updated successfully";
    }


    private boolean invalidRate(BigDecimal rate) {
        return rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.valueOf(100)) > 0;
    }

    public Customer currentCustomer() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return customerRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Account not found"));
    }

    public List<Booking> getBookingsByCustomer(int customerId) {
        if (currentCustomer().getCustomerId() != customerId) {
            throw new ResponseStatusException(FORBIDDEN, "Booking belongs to another customer");
        }
        return bookingRepository.findByCustomer_CustomerId(customerId);
    }

    @Transactional
    public String finalizeBooking(int bookingId) {
        Booking booking = ownedBooking(bookingRepository.lockById(bookingId).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Booking not found")));
        if (booking.getStatus() != VERIFIED) {
            throw new ResponseStatusException(CONFLICT, "Only verified bookings can be finalized");
        }
        Bill bill = billRepository.save(calculateBill(booking, booking.getDistance(), booking.getWaitingTime()));
        booking.setBill(bill);
        booking.setFare(bill.getTotalAmount());
        booking.setStatus(FINALIZED);
        jdbc.update("delete from booking_location where booking_id = ?", bookingId);
        return "Booking finalized successfully";
    }

    public Bill getBill(int bookingId) {
        ownedBooking(bookingRepository.findById(bookingId).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Booking not found")));
        return billRepository.findByBooking_BookingId(bookingId).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Bill not found"));
    }

    private Booking ownedBooking(Booking booking) {
        if (booking.getCustomer().getCustomerId() != currentCustomer().getCustomerId()) {
            throw new ResponseStatusException(FORBIDDEN, "Booking belongs to another customer");
        }
        return booking;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Customer customer = customerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + customer.getRole().toUpperCase()));

        return new org.springframework.security.core.userdetails.User(
                customer.getUsername(),
                customer.getPassword(),
                authorities
        );
    }

    public List<Customer> getCustomer() {
        return customerRepository.findAll();
    }

    public Optional<Customer> getCustomerByUsername(String username) {
        return customerRepository.findByUsername(username);
    }

    @Transactional
    public void deleteBooking(int bookingId) {
        Booking booking = ownedBooking(bookingRepository.lockById(bookingId).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Booking not found")));
        if (booking.getStatus() != PENDING) {
            throw new ResponseStatusException(CONFLICT, "Only pending bookings can be cancelled");
        }
        booking.setStatus(CANCELLED);
    }
}
