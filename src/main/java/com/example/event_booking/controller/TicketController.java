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
@RequestMapping("/api/events/{eventId}/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    // 1. POST /api/events/{eventId}/tickets: Tạo hạng vé lồng trực tiếp trong Event
    @PostMapping
    public ResponseEntity<String> createTicketType(
            @PathVariable Long eventId, 
            @Valid @RequestBody TicketRequestDTO dto) {
        
        dto.setEventId(eventId); // Ép cứng ID sự kiện từ URL gán thẳng vào DTO để tăng tính bảo mật
        ticketService.createTicketType(dto);
        return new ResponseEntity<>("Tạo hạng vé cho sự kiện thành công!", HttpStatus.CREATED);
    }

    // 2. GET /api/events/{eventId}/tickets: Lấy toàn bộ hạng vé (Hết vé vẫn hiển thị, <5% báo true)
    @GetMapping
    public ResponseEntity<List<TicketSummaryInfo>> getTicketsByEvent(@PathVariable Long eventId) {
        List<TicketSummaryInfo> tickets = ticketService.getTicketsByEvent(eventId);
        return ResponseEntity.ok(tickets);
    }
}