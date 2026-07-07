package com.example.event_booking.customer;

import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;

public interface CustomerService {
    // F7: Đăng ký tài khoản khách hàng mới
    CustomerResponseDTO registerCustomer(CustomerRequestDTO dto);
    
    // Lấy thông tin chi tiết cá nhân phục vụ cho luồng booking đối chiếu
    CustomerResponseDTO getCustomerById(Long id);
}