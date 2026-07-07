package com.example.event_booking.controller;

import com.example.event_booking.ticket.TicketService;
import com.example.event_booking.ticket.dto.TicketRequestDTO;
import com.example.event_booking.ticket.dto.TicketSummaryInfo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    // POST /api/tickets: Định cấu hình hạng vé mới cho sự kiện [cite: 84]
    @PostMapping
    public ResponseEntity<String> createTicketType(@Valid @RequestBody TicketRequestDTO dto) {
        ticketService.createTicketType(dto);
        return new ResponseEntity<>("Tạo hạng vé thành công!", HttpStatus.CREATED);
    }

    // GET /api/tickets/event/{eventId}/available: API hiển thị danh sách vé còn chỗ tối ưu cho khách mua [cite: 84]
    @GetMapping("/event/{eventId}/available")
    public ResponseEntity<List<TicketSummaryInfo>> getAvailableTickets(@PathVariable Long eventId) {
        List<TicketSummaryInfo> availableTickets = ticketService.getAvailableTicketsByEvent(eventId);
        return ResponseEntity.ok(availableTickets);
    }
}