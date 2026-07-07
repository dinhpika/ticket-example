package com.example.event_booking.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByReference(String reference);
    List<Booking> findByCustomerId(Long customerId); // Phục vụ API tìm lịch sử mua vé của khách
}