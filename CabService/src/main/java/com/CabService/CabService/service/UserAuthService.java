package com.CabService.CabService.service;
import com.CabService.CabService.model.Customer;
import com.CabService.CabService.repo.CustomerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserAuthService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AuthenticationManager authManager;

    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    public Customer addUser(Customer customer) {
        customer.setPassword(encoder.encode(customer.getPassword()));
        return customerRepository.save(customer);
    }

    public String verify(Customer customer) {
        try {
            Authentication authentication = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(customer.getUsername(), customer.getPassword()));
            return authentication.isAuthenticated() ? "Authenticated" : "Fail";
        } catch (org.springframework.security.authentication.BadCredentialsException
                 | org.springframework.security.core.userdetails.UsernameNotFoundException ex) {
            return "Fail";
        }
    }
}
