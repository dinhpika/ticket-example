package com.example.event_booking.customer;

import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CustomerService {
    // 1. Luồng nhận diện hoặc tự đăng ký ẩn danh khi điền email thanh toán
    CustomerResponseDTO identifyOrCreateCustomer(CustomerRequestDTO dto);
    
    // 2. Luồng tự do tra cứu lịch sử đặt vé bằng Email
    List<BookingResponseDTO> getCustomerBookingHistory(String email);
    
    CustomerResponseDTO getCustomerById(Long id);
    
    // 3. Luồng quản trị tìm kiếm dành cho Admin (Ưu tiên Email > Tên)
    Page<CustomerResponseDTO> getAllCustomersForAdmin(String keyword, Pageable pageable);
}