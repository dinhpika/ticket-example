package com.example.event_booking.event;

import com.example.event_booking.event.dto.EventRequestDTO;
import com.example.event_booking.event.dto.EventResponseDTO;
import com.example.event_booking.event.dto.EventMinifiedInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface EventService {
    EventResponseDTO createEvent(EventRequestDTO dto);
    
    EventResponseDTO getEventById(Long id);
    
    Page<EventMinifiedInfo> getMinifiedEvents(String category, String venue, Instant startTime, Pageable pageable);
}