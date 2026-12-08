package com.CabService.CabService.service;

import com.CabService.CabService.model.Booking;
import com.CabService.CabService.model.Driver;
import com.CabService.CabService.repo.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.CabService.CabService.model.BookingStatus.ACCEPTED;
import static com.CabService.CabService.model.BookingStatus.VERIFIED;
import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
public class TripTrackingService {
    private final BookingRepository bookings;
    private final CustomerService accounts;
    private final JdbcTemplate jdbc;

    public record Location(Double latitude, Double longitude, Instant recordedAt) {}

    public record TrackingResponse(Double latitude, Double longitude, Instant recordedAt,
                                   Double straightLineDistanceToPickupMeters) {}

    @Transactional
    public void update(int bookingId, Location location) {
        Booking booking = findAndLock(bookingId);
        Driver driver = accounts.currentCustomer().getDriver();
        if (driver == null || driver.getDriverId() != booking.getAssignedDriver().getDriverId()) {
            throw new ResponseStatusException(FORBIDDEN, "This booking is assigned to another driver");
        }
        requireActive(booking);
        Instant now = Instant.now();
        if (!validCoordinates(location.latitude(), location.longitude()) || location.recordedAt() == null
                || location.recordedAt().isAfter(now.plusSeconds(10))
                || location.recordedAt().isBefore(now.minusSeconds(60))) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid coordinates or timestamp");
        }
        Instant recordedAt = location.recordedAt().truncatedTo(ChronoUnit.MICROS);
        Location previous = latest(bookingId);
        if (previous != null && !recordedAt.isAfter(previous.recordedAt())) {
            throw new ResponseStatusException(CONFLICT, "Location update is older than or equal to the latest update");
        }
        if (previous == null) {
            jdbc.update("insert into booking_location values (?, ?, ?, ?)",
                    bookingId, location.latitude(), location.longitude(), Timestamp.from(recordedAt));
        } else {
            jdbc.update("update booking_location set latitude = ?, longitude = ?, recorded_at = ? where booking_id = ?",
                    location.latitude(), location.longitude(), Timestamp.from(recordedAt), bookingId);
        }
    }

    @Transactional
    public TrackingResponse read(int bookingId) {
        Booking booking = findAndLock(bookingId);
        if (booking.getCustomer().getCustomerId() != accounts.currentCustomer().getCustomerId()) {
            throw new ResponseStatusException(FORBIDDEN, "Booking belongs to another customer");
        }
        requireActive(booking);
        Location location = latest(bookingId);
        if (location == null) {
            throw new ResponseStatusException(NOT_FOUND, "Driver location has not been shared");
        }
        Double distance = null;
        if (booking.getPickupLatitude() != null) {
            distance = jdbc.queryForObject(
                    "select ST_Distance_Sphere(POINT(?, ?), POINT(?, ?))", Double.class,
                    location.longitude(), location.latitude(), booking.getPickupLongitude(), booking.getPickupLatitude());
        }
        return new TrackingResponse(location.latitude(), location.longitude(), location.recordedAt(), distance);
    }

    private Booking findAndLock(int bookingId) {
        return bookings.lockById(bookingId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Booking not found"));
    }

    private void requireActive(Booking booking) {
        if (booking.getStatus() != ACCEPTED && booking.getStatus() != VERIFIED) {
            throw new ResponseStatusException(CONFLICT, "Location sharing is only available during active bookings");
        }
    }

    private Location latest(int bookingId) {
        return jdbc.query("select latitude, longitude, recorded_at from booking_location where booking_id = ?",
                rs -> rs.next() ? new Location(rs.getDouble(1), rs.getDouble(2), rs.getTimestamp(3).toInstant()) : null,
                bookingId);
    }

    public static boolean validCoordinates(Double latitude, Double longitude) {
        return latitude != null && latitude >= -90 && latitude <= 90
                && longitude != null && longitude > -180 && longitude <= 180;
    }
}
