package com.example.event_booking.controller;

import com.example.event_booking.customer.CustomerService;
import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService; // Gọi qua Interface

    // POST /api/customers: Đăng ký một tài khoản khách hàng mới
    @PostMapping
    public ResponseEntity<CustomerResponseDTO> registerCustomer(@Valid @RequestBody CustomerRequestDTO dto) {
        CustomerResponseDTO response = customerService.registerCustomer(dto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}