package com.example.event_booking.controller;

import com.example.event_booking.booking.BookingService;
import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    // POST /api/bookings: Tạo đơn hàng đặt vé (Giữ kho/chỗ tạm thời)
    @PostMapping
    public ResponseEntity<BookingResponseDTO> createBooking(@Valid @RequestBody BookingRequestDTO dto) {
        BookingResponseDTO response = bookingService.createBooking(dto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // POST /api/bookings/{id}/pay: Giả lập thanh toán hóa đơn thành công
    @PostMapping("/{id}/pay")
    public ResponseEntity<BookingResponseDTO> simulatePayment(@PathVariable Long id) {
        BookingResponseDTO response = bookingService.simulatePayment(id);
        return ResponseEntity.ok(response);
    }

    // POST /api/bookings/{id}/cancel: Hủy đơn hàng và giải phóng lại vé vào kho dữ liệu
    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponseDTO> cancelBooking(@PathVariable Long id) {
        BookingResponseDTO response = bookingService.cancelBooking(id);
        return ResponseEntity.ok(response);
    }

    // GET /api/customers/{customerId}/bookings: Xem lịch sử tất cả giao dịch đặt vé của 1 khách hàng
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<BookingResponseDTO>> getCustomerBookings(@PathVariable Long customerId) {
        List<BookingResponseDTO> response = bookingService.getBookingsByCustomer(customerId);
        return ResponseEntity.ok(response);
    }
}