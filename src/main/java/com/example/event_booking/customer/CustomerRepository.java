package com.example.event_booking.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    
    // Kiểm tra xem email đã tồn tại trong hệ thống chưa
    boolean existsByEmail(String email);
    
    // Tìm kiếm khách hàng qua email (hữu ích cho luồng auth sau này)
    Optional<Customer> findByEmail(String email);
}