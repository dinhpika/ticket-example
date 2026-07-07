package com.example.event_booking.booking;

import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import java.util.List;

public interface BookingService {
    BookingResponseDTO createBooking(BookingRequestDTO dto); // F4: Tạo đơn giữ vé tạm thời (PENDING)
    
    BookingResponseDTO simulatePayment(Long id);           // F5: Giả lập thanh toán (PAID -> CONFIRMED)
    
    BookingResponseDTO cancelBooking(Long id);             // F5: Hủy đơn, hoàn trả lại số lượng vé vào kho
    
    List<BookingResponseDTO> getBookingsByCustomer(Long customerId); // Xem lịch sử giao dịch của khách
}