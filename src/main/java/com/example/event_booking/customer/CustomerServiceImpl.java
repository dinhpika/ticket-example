package com.example.event_booking.customer;

import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;
import com.example.event_booking.booking.Booking;
import com.example.event_booking.booking.BookingRepository;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository; // Inject sang module Booking để trích xuất lịch sử hóa đơn nhanh

    @Override
    @Transactional
    public CustomerResponseDTO identifyOrCreateCustomer(CustomerRequestDTO dto) {
        String email = dto.getEmail().trim().toLowerCase();
        
        Optional<Customer> existingCustomer = customerRepository.findByEmail(email);
        if (existingCustomer.isPresent()) {
            return convertToResponseDTO(existingCustomer.get()); // Email cũ đã mua vé -> Trả về thông tin cũ để map đơn hàng
        }

        // Email mới tinh -> Tự động đăng ký tài khoản ngầm (Guest Checkout)
        String finalName = (dto.getName() == null || dto.getName().isBlank()) 
                ? "Khách hàng ẩn danh" 
                : dto.getName().trim();

        Customer newCustomer = Customer.builder()
                .name(finalName)
                .email(email)
                .build();

        return convertToResponseDTO(customerRepository.save(newCustomer));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getCustomerBookingHistory(String email) {
        String normalizedEmail = email.trim().toLowerCase();

        // 1. Tra cứu thực thể khách hàng dựa theo email cung cấp
        Customer customer = customerRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new RuntimeException("Email này chưa từng thực hiện giao dịch nào trên hệ thống!"));

        // 2. Tìm toàn bộ danh sách đơn đặt vé thuộc về customerId này
        List<Booking> bookings = bookingRepository.findByCustomerId(customer.getId());

        // 3. Khớp dữ liệu chuyển đổi sang danh sách BookingResponseDTO chuẩn để trả về UI
        return bookings.stream().map(booking -> {
            List<BookingResponseDTO.ItemResponse> itemDTOs = booking.getItems().stream()
                    .map(item -> BookingResponseDTO.ItemResponse.builder()
                            .ticketTypeId(item.getTicketType().getId())
                            .ticketTypeName(item.getTicketType().getName())
                            .quantity(item.getQuantity())
                            .unitPrice(item.getUnitPrice())
                            .build())
                    .collect(Collectors.toList());

            return BookingResponseDTO.builder()
                    .id(booking.getId())
                    .reference(booking.getReference())
                    .customerId(booking.getCustomer().getId())
                    .status(booking.getStatus().name())
                    .totalAmount(booking.getTotalAmount())
                    .createdAt(booking.getCreatedAt())
                    .items(itemDTOs)
                    .build();
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponseDTO getCustomerById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khách hàng với ID: " + id));
        return convertToResponseDTO(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerResponseDTO> getAllCustomersForAdmin(String keyword, Pageable pageable) {
        return customerRepository.searchCustomersForAdmin(keyword, pageable)
                .map(this::convertToResponseDTO);
    }

    private CustomerResponseDTO convertToResponseDTO(Customer customer) {
        return CustomerResponseDTO.builder()
                .id(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .build();
    }
}