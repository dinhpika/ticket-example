package com.example.event_booking.controller;

import com.example.event_booking.booking.BookingService;
import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponseDTO> createBooking(@Valid @RequestBody BookingRequestDTO dto) {
        BookingResponseDTO response = bookingService.createBooking(dto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<BookingResponseDTO> simulatePayment(@PathVariable Long id) {
        BookingResponseDTO response = bookingService.simulatePayment(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponseDTO> cancelBooking(@PathVariable Long id) {
        BookingResponseDTO response = bookingService.cancelBooking(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<BookingResponseDTO>> getCustomerBookings(@PathVariable Long customerId) {
        List<BookingResponseDTO> response = bookingService.getBookingsByCustomer(customerId);
        return ResponseEntity.ok(response);
    }

    // API CẢI TIẾN: Hỗ trợ truyền param chuyển dịch loại mệnh giá hóa đơn vạn năng
    // GET /api/bookings/{id}/confirmation?currency=USD
    @GetMapping("/{id}/confirmation")
    public ResponseEntity<InputStreamResource> downloadBookingConfirmation(
            @PathVariable Long id,
            @RequestParam(defaultValue = "VND") String currency) { // Nhận động các mã USD, EUR, JPY, CNY từ Client
        
        java.io.ByteArrayInputStream pdfStream = bookingService.getBookingPdfConfirmation(id, currency);

        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Disposition", "attachment; filename=booking-confirmation-" + id + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_PDF)
                .body(new InputStreamResource(pdfStream));
    }
}