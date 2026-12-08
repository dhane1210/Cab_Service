package com.CabService.CabService.config;

import com.CabService.CabService.model.Car;
import com.CabService.CabService.model.Customer;
import com.CabService.CabService.model.Driver;
import com.CabService.CabService.repo.CarRepository;
import com.CabService.CabService.repo.CustomerRepository;
import com.CabService.CabService.repo.DriverRepository;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
@Profile("demo")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class DemoConfig {
    @Bean
    ApplicationRunner demoAccounts(CustomerRepository customers, DriverRepository drivers, CarRepository cars,
                                   @Value("${DEMO_ADMIN_PASSWORD}") String adminPassword,
                                   @Value("${DEMO_DRIVER_PASSWORD}") String driverPassword) {
        return args -> {
            if (adminPassword.isBlank() || driverPassword.isBlank()) {
                throw new IllegalArgumentException("Demo passwords must be nonempty");
            }
            if (customers.findByUsername("demo-admin").isEmpty()) {
                customers.save(account("demo-admin", adminPassword, "ADMIN"));
            }
            if (customers.findByUsername("demo-driver").isEmpty()) {
                Car car = cars.save(new Car(0, "Demo Sedan", "DEMO-01", false));
                Driver driver = drivers.save(new Driver(0, "Demo Driver", "DEMO-LICENSE", null, true, car));
                Customer account = account("demo-driver", driverPassword, "DRIVER");
                account.setDriver(driver);
                customers.save(account);
            }
        };
    }

    private Customer account(String username, String password, String role) {
        Customer account = new Customer();
        account.setUsername(username);
        account.setPassword(new BCryptPasswordEncoder(12).encode(password));
        account.setRole(role);
        return account;
    }
}
