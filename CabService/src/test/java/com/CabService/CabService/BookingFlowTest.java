package com.CabService.CabService;

import com.CabService.CabService.model.*;
import com.CabService.CabService.repo.*;
import com.CabService.CabService.service.JWTService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowTest {
    @Autowired MockMvc mvc;
    @Autowired CustomerRepository customers;
    @Autowired DriverRepository drivers;
    @Autowired CarRepository cars;
    @Autowired BookingRepository bookings;
    @Autowired JWTService jwt;

    @Test
    void bookingCanOnlyBeCompletedByItsParticipants() throws Exception {
        Driver driver = drivers.save(new Driver(0, "Driver", "Demo license", null, true,
                cars.save(new Car(0, "Sedan", "Demo plate", false))));
        Customer owner = account("CUSTOMER", null);
        Customer stranger = account("CUSTOMER", null);
        String adminToken = bearer(account("ADMIN", null));
        String driverToken = bearer(account("DRIVER", driver));
        String ownerToken = bearer(owner);
        mvc.perform(post("/user/add-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"username":"profile-test","password":"test-password","address":"%s"}
                            """.formatted("x".repeat(256))))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/user/check-session").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/customer/route-quote").header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"pickup":{"longitude":79.8612},"dropoff":{"latitude":6.9280,"longitude":79.8620}}
                            """))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/admin/all-bookings")).andExpect(status().isUnauthorized());
        mvc.perform(get("/customer/available-drivers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/customer/available-drivers").header("Authorization", driverToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/customer/available-drivers").header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.driverId == " + driver.getDriverId() + ")].carModel").value(
                        org.hamcrest.Matchers.contains("Sedan")))
                .andExpect(jsonPath("$[?(@.driverId == " + driver.getDriverId() + ")].phone").isEmpty());

        mvc.perform(get("/admin/all-bookings").header("Authorization", ownerToken))
                .andExpect(status().isForbidden());

        mvc.perform(post("/customer/add-booking").header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"startLocation":"University","endLocation":"Station","distance":10,
                             "driverId":%d,"pickupLatitude":6.9280}
                            """.formatted(driver.getDriverId())))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/customer/add-booking").header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"startLocation":"University","endLocation":"Station",
                             "distance":10,"waitingTime":5,"driverId":%d,"customerId":%d,"fare":1,
                             "pickupLatitude":6.9280,"pickupLongitude":79.8620}
                            """.formatted(driver.getDriverId(), stranger.getCustomerId())))
                .andExpect(status().isOk());

        Booking competing = new Booking();
        competing.setCustomer(owner);
        competing.setAssignedDriver(driver);
        competing.setStatus(BookingStatus.PENDING);
        competing.setWaitingTime(5);
        competing.setDistance(10);
        competing.setPickupLatitude(6.9280);
        competing.setPickupLongitude(79.8620);
        int originalId = bookings.findByCustomer_CustomerId(owner.getCustomerId()).get(0).getBookingId();
        int competingId = bookings.save(competing).getBookingId();
        mvc.perform(get("/customer/view-bookings/{id}", owner.getCustomerId()).header("Authorization", ownerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].customer.password").doesNotExist());
        mvc.perform(put("/customer/finalize-booking/{id}", originalId).header("Authorization", ownerToken))
                .andExpect(status().isConflict());
        int bookingId = acceptOneOfTwoBookings(originalId, competingId, adminToken);
        mvc.perform(get("/customer/available-drivers").header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.driverId == " + driver.getDriverId() + ")]").isEmpty());

        String locationPath = "/customer/bookings/{id}/location";
        String updatePath = "/driver/bookings/{id}/location";
        Instant updateTime = Instant.now();
        String location = """
                {"latitude":6.9271,"longitude":79.8612,"recordedAt":"%s"}
                """.formatted(updateTime);
        mvc.perform(get(locationPath, bookingId).header("Authorization", ownerToken))
                .andExpect(status().isNotFound());
        mvc.perform(put(updatePath, bookingId).header("Authorization", bearer(account("DRIVER", null)))
                        .contentType(MediaType.APPLICATION_JSON).content(location))
                .andExpect(status().isForbidden());
        mvc.perform(put(updatePath, bookingId).header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON).content(location.replace("6.9271", "91")))
                .andExpect(status().isBadRequest());
        mvc.perform(put(updatePath, bookingId).header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON).content(location))
                .andExpect(status().isNoContent());
        mvc.perform(put(updatePath, bookingId).header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(location.replace(updateTime.toString(), updateTime.minusSeconds(1).toString())))
                .andExpect(status().isConflict());
        mvc.perform(get(locationPath, bookingId).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());
        mvc.perform(get(locationPath, bookingId).header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").value(6.9271))
                .andExpect(jsonPath("$.straightLineDistanceToPickupMeters").value(
                        org.hamcrest.Matchers.closeTo(133.6, 1.0)));
        mvc.perform(post("/driver/verify-customer").header("Authorization", driverToken)
                        .param("driverId", String.valueOf(driver.getDriverId()))
                        .param("customerId", String.valueOf(owner.getCustomerId())))
                .andExpect(status().isOk());
        mvc.perform(put("/customer/finalize-booking/{id}", bookingId).header("Authorization", ownerToken))
                .andExpect(status().isOk());
        mvc.perform(put("/customer/finalize-booking/{id}", bookingId).header("Authorization", ownerToken))
                .andExpect(status().isConflict());
        mvc.perform(get(locationPath, bookingId).header("Authorization", ownerToken))
                .andExpect(status().isConflict());
        mvc.perform(put(updatePath, bookingId).header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON).content(location))
                .andExpect(status().isConflict());
        mvc.perform(get("/customer/view-bill/{id}", bookingId).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/customer/view-bill/{id}", bookingId).header("Authorization", ownerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalAmount").value(1165.0));
    }

    private int acceptOneOfTwoBookings(int first, int second, String adminToken) throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        try {
            var results = executor.invokeAll(List.<java.util.concurrent.Callable<Integer>>of(
                    () -> acceptStatus(first, adminToken),
                    () -> acceptStatus(second, adminToken)), 10, TimeUnit.SECONDS);
            int firstStatus = results.get(0).get();
            int secondStatus = results.get(1).get();
            org.assertj.core.api.Assertions.assertThat(List.of(firstStatus, secondStatus))
                    .containsExactlyInAnyOrder(200, 409);
            return firstStatus == 200 ? first : second;
        } finally {
            executor.shutdownNow();
        }
    }

    private int acceptStatus(int bookingId, String adminToken) throws Exception {
        return mvc.perform(put("/admin/accept-booking/{id}", bookingId).header("Authorization", adminToken))
                .andReturn().getResponse().getStatus();
    }

    private Customer account(String role, Driver driver) {
        Customer account = new Customer();
        account.setUsername(UUID.randomUUID().toString());
        account.setPassword("unused-in-token-based-test");
        account.setRole(role);
        account.setDriver(driver);
        return customers.save(account);
    }

    private String bearer(Customer account) {
        return "Bearer " + jwt.generateToken(account.getUsername(), account.getRole());
    }
}
