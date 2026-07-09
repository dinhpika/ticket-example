package com.example.event_booking.controller;

import com.example.event_booking.event.EventService;
import com.example.event_booking.event.dto.EventRequestDTO;
import com.example.event_booking.event.dto.EventResponseDTO;
import com.example.event_booking.event.dto.EventMinifiedInfo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @PostMapping
    public ResponseEntity<EventResponseDTO> createEvent(@Valid @RequestBody EventRequestDTO dto) {
        EventResponseDTO response = eventService.createEvent(dto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET /api/events: Hỗ trợ tìm kiếm không dấu + bộ lọc khoảng thời gian A -> B
    @GetMapping
    public ResponseEntity<Page<EventMinifiedInfo>> searchEvents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Instant startRange, // Ngày bắt đầu khoảng lọc
            @RequestParam(required = false) Instant endRange,   // Ngày kết thúc khoảng lọc
            @PageableDefault(size = 10) Pageable pageable) {
        
        Page<EventMinifiedInfo> events = eventService.searchEvents(keyword, startRange, endRange, pageable);
        return ResponseEntity.ok(events);
    }

    @GetMapping("/category/{categoryName}")
    public ResponseEntity<Page<EventMinifiedInfo>> getEventsByCategory(
            @PathVariable String categoryName,
            @PageableDefault(size = 12) Pageable pageable) {
        
        Page<EventMinifiedInfo> events = eventService.getEventsByCategoryForSeo(categoryName, pageable);
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponseDTO> getEventById(@PathVariable Long id) {
        EventResponseDTO response = eventService.getEventById(id);
        return ResponseEntity.ok(response);
    }
}