package com.example.event_booking.ticket;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    /**
     * 1. API LẤY DANH SÁCH HẠNG VÉ THEO EVENT ID
     * GET http://localhost:8080/api/tickets/event/{eventId}
     */
    @GetMapping("/event/{eventId}")
    public ResponseEntity<List<TicketType>> getTicketTypesByEvent(@PathVariable Long eventId) {
        List<TicketType> tickets = ticketService.getTicketTypesByEvent(eventId);
        return ResponseEntity.ok(tickets);
    }

    /**
     * 2. API TẠO THÊM HẠNG VÉ MỚI CHO SỰ KIỆN
     * POST http://localhost:8080/api/tickets/event/{eventId}
     */
    @PostMapping("/event/{eventId}")
    public ResponseEntity<TicketType> createTicketType(
            @PathVariable Long eventId, 
            @RequestBody TicketType newTicket) {
        // Ép dữ liệu JSON từ Postman thành thực thể TicketType
        TicketType savedTicket = ticketService.createTicketType(eventId, newTicket);
        return new ResponseEntity<>(savedTicket, HttpStatus.CREATED); // Trả về 201 Created
    }

    /**
     * 3. API TÌM KIẾM VÀ PHÂN TRANG VÉ THÔNG MINH (CẠO DẤU TIẾNG VIỆT + LỌC GIÁ)
     * GET http://localhost:8080/api/tickets/search?keyword=...&category=...&maxPrice=...&page=0&size=10
     */
    @GetMapping("/search")
    public ResponseEntity<Page<TicketType>> searchAvailableTickets(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "price") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        // Cấu hình bộ phân trang và sắp xếp (Mặc định xếp từ vé rẻ nhất lên vé đắt nhất)
        Sort sort = sortDir.equalsIgnoreCase("desc") 
                ? Sort.by(sortBy).descending() 
                : Sort.by(sortBy).ascending();
                
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TicketType> tickets = ticketService.searchAvailableTickets(keyword, category, maxPrice, pageable);
        return ResponseEntity.ok(tickets);
    }
}