package com.example.event_booking.controller;

import com.example.event_booking.customer.CustomerService;
import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    // 1. POST /api/customers/identify: Chốt chặn thông minh khi khách gõ email bấm thanh toán hoặc đăng nhập ngầm
    @PostMapping("/identify")
    public ResponseEntity<CustomerResponseDTO> identifyForCheckout(@Valid @RequestBody CustomerRequestDTO dto) {
        CustomerResponseDTO response = customerService.identifyOrCreateCustomer(dto);
        return ResponseEntity.ok(response);
    }

    // 2. GET /api/customers/history: Khách hàng tự do tra cứu lịch sử mua vé của chính mình qua tham số ?email=
    @GetMapping("/history")
    public ResponseEntity<List<BookingResponseDTO>> getMyBookingHistory(@RequestParam String email) {
        List<BookingResponseDTO> history = customerService.getCustomerBookingHistory(email);
        return ResponseEntity.ok(history);
    }

    // 3. GET /api/customers: Endpoint dành cho Admin tìm kiếm người dùng nâng cao (Ưu tiên Email > Tên)
    @GetMapping
    public ResponseEntity<Page<CustomerResponseDTO>> getCustomersForAdmin(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 10) Pageable pageable) {
        
        Page<CustomerResponseDTO> customers = customerService.getAllCustomersForAdmin(keyword, pageable);
        return ResponseEntity.ok(customers);
    }

    // 4. GET /api/customers/{id}: Tra cứu thông tin khách hàng chi tiết theo ID
    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponseDTO> getCustomerById(@PathVariable Long id) {
        CustomerResponseDTO response = customerService.getCustomerById(id);
        return ResponseEntity.ok(response);
    }
}