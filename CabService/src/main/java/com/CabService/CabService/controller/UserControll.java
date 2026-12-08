package com.CabService.CabService.controller;

import com.CabService.CabService.model.Customer;
import com.CabService.CabService.service.CustomerService;
import com.CabService.CabService.service.JWTService;
import com.CabService.CabService.service.UserAuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserControll {

    @Autowired
    private JWTService jwtService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private UserAuthService userAuthService;

    record AccountResponse(int customerId, String username, String role, Integer driverId) {
        static AccountResponse from(Customer account) {
            Integer driverId = account.getDriver() == null ? null : account.getDriver().getDriverId();
            return new AccountResponse(account.getCustomerId(), account.getUsername(), account.getRole(), driverId);
        }
    }

    @PostMapping("/add-user")
    public ResponseEntity<Map<String, String>> addCustomer(@RequestBody Customer customer) {
        if (!validCredentials(customer) || tooLong(customer.getAddress())
                || tooLong(customer.getPhone()) || tooLong(customer.getNic())) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter a username and password. Profile fields must be at most 255 characters and passwords at most 72 UTF-8 bytes.");
        }
        customer.setUsername(customer.getUsername().strip());
        String role = "CUSTOMER";
        customer.setDriver(null);
        customer.setCustomerId(0);
        customer.setRole(role);
        Customer savedCustomer;
        try {
            savedCustomer = userAuthService.addUser(customer);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT, "Username already in use");
        }

        String token = jwtService.generateToken(customer.getUsername(), role);


        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("id", String.valueOf(savedCustomer.getCustomerId()));
        response.put("username", savedCustomer.getUsername());
        response.put("role", savedCustomer.getRole());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-customer")
    public List<AccountResponse> getCustomers() {
        return customerService.getCustomer().stream().map(AccountResponse::from).toList();
    }

    private boolean validCredentials(Customer customer) {
        return customer.getUsername() != null && !customer.getUsername().isBlank()
                && !tooLong(customer.getUsername().strip()) && customer.getPassword() != null
                && !customer.getPassword().isBlank()
                && customer.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }

    private boolean tooLong(String value) {
        return value != null && value.codePointCount(0, value.length()) > 255;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Customer customer) {
        if (!validCredentials(customer)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Enter a valid username and password"));
        }
        customer.setUsername(customer.getUsername().strip());
        String token = userAuthService.verify(customer);
        if (token.equals("Fail")) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }


        Customer loggedInUser = customerService.getCustomerByUsername(customer.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));


        String newToken = jwtService.generateToken(loggedInUser.getUsername(), loggedInUser.getRole());


        Map<String, String> response = new HashMap<>();
        response.put("token", newToken);
        response.put("id", String.valueOf(loggedInUser.getCustomerId()));
        response.put("username", loggedInUser.getUsername());
        response.put("role", loggedInUser.getRole());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/check-session")
    public ResponseEntity<?> checkSession(@RequestHeader("Authorization") String token) {
        try {

            String username = jwtService.extractUserName(token.replace("Bearer ", ""));


            Customer customer = customerService.getCustomerByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));


            return ResponseEntity.ok(AccountResponse.from(customer));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
        }
    }

}
