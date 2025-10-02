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

    @PostMapping("/add-user")
    public ResponseEntity<Map<String, String>> addCustomer(@RequestBody Customer customer) {
        String role;
        if ("admin".equals(customer.getUsername()) && "admin".equals(customer.getPassword())) {
            role = "ADMIN"; 
        } else {
            role = "CUSTOMER"; 
        }
        customer.setRole(role); 
        Customer savedCustomer = userAuthService.addUser(customer); 

        String token = jwtService.generateToken(customer.getUsername(), role);


        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("id", String.valueOf(savedCustomer.getCustomerId()));
        response.put("username", savedCustomer.getUsername());
        response.put("role", savedCustomer.getRole());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-customer")
    public List<Customer> getCustomers() {
        return customerService.getCustomer();
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Customer customer) {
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

 
            return ResponseEntity.ok(customer);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
        }
    }

}
