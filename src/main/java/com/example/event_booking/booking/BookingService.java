package com.example.event_booking.booking;

import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import java.io.ByteArrayInputStream;
import java.util.List;

public interface BookingService {
    BookingResponseDTO createBooking(BookingRequestDTO dto); 
    BookingResponseDTO simulatePayment(Long id);           
    BookingResponseDTO cancelBooking(Long id);             
    List<BookingResponseDTO> getBookingsByCustomer(Long customerId);
    
    // Hàm sinh file PDF nhận thêm tham số cấu hình mã tiền tệ quy đổi
    ByteArrayInputStream getBookingPdfConfirmation(Long bookingId, String currency);
}