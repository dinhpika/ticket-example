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

    // POST /api/events: Tạo sự kiện mới sử dụng EventRequestDTO
    @PostMapping
    public ResponseEntity<EventResponseDTO> createEvent(@Valid @RequestBody EventRequestDTO dto) {
        EventResponseDTO response = eventService.createEvent(dto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET /api/events: Lấy danh sách rút gọn tối ưu hiệu năng kèm bộ lọc phân trang
    @GetMapping
    public ResponseEntity<Page<EventMinifiedInfo>> getAllEvents(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String venue,
            @RequestParam(required = false) Instant startTime,
            @PageableDefault(size = 10) Pageable pageable) {
        
        Page<EventMinifiedInfo> events = eventService.getMinifiedEvents(category, venue, startTime, pageable);
        return ResponseEntity.ok(events);
    }

    // GET /api/events/{id}: Chi tiết một sự kiện đầy đủ các cột
    @GetMapping("/{id}")
    public ResponseEntity<EventResponseDTO> getEventById(@PathVariable Long id) {
        EventResponseDTO response = eventService.getEventById(id);
        return ResponseEntity.ok(response);
    }
}