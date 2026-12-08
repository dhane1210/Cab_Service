package com.CabService.CabService.repo;

import com.CabService.CabService.model.Booking;
import com.CabService.CabService.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Integer> {


    List<Booking> findByCustomer_CustomerId(int customerId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.bookingId = :id")
    java.util.Optional<Booking> lockById(@Param("id") int id);

    java.util.Optional<Booking> findByAssignedDriver_DriverIdAndStatusIn(
            int driverId, java.util.Collection<com.CabService.CabService.model.BookingStatus> statuses);

    @Query("select distinct b.assignedDriver from Booking b where b.status in :statuses")
    List<Driver> findDriversAssignedToActiveBookings(
            @Param("statuses") java.util.Collection<com.CabService.CabService.model.BookingStatus> statuses);
}
