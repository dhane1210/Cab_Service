package com.CabService.CabService.repo;

import com.CabService.CabService.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Integer> {

    @Query("SELECT d FROM Driver d WHERE d.isAvailable = true")
    List<Driver> findAvailableDrivers();


    @Query("SELECT d FROM Driver d WHERE d.assignedCar IS NOT NULL")
    List<Driver> findDriversWithAssignedCars();

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select d from Driver d where d.driverId = :id")
    java.util.Optional<Driver> lockById(@org.springframework.data.repository.query.Param("id") int id);
    @Query("""
            select d from Driver d join fetch d.assignedCar
            where d.isAvailable = true and not exists (
                select 1 from Booking b where b.assignedDriver = d and b.status in :busyStatuses
            )
            order by d.driverId
            """)
    List<Driver> findBookableDrivers(
            @org.springframework.data.repository.query.Param("busyStatuses")
            List<com.CabService.CabService.model.BookingStatus> busyStatuses);
}
