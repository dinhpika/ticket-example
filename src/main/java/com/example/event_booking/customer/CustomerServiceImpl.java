package com.example.event_booking.customer;

import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service // <-- Annotation chí mạng giúp Spring Boot nhận diện và tạo Bean thành công
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional
    public CustomerResponseDTO registerCustomer(CustomerRequestDTO dto) {
        // Nghiệp vụ: Chặn trùng lặp email hệ thống
        if (customerRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email '" + dto.getEmail() + "' đã được sử dụng bởi tài khoản khác!");
        }

        Customer customer = Customer.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .build();

        Customer savedCustomer = customerRepository.save(customer);
        return convertToResponseDTO(savedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponseDTO getCustomerById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khách hàng với ID: " + id));
        return convertToResponseDTO(customer);
    }

    // Hàm helper chuyển đổi Entity sang DTO để trả về lớp ngoài
    private CustomerResponseDTO convertToResponseDTO(Customer customer) {
        return CustomerResponseDTO.builder()
                .id(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .build();
    }
}