package com.example.event_booking.event;

import com.example.event_booking.event.dto.EventRequestDTO;
import com.example.event_booking.event.dto.EventResponseDTO;
import com.example.event_booking.event.dto.EventMinifiedInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;

    @Override
    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO dto) {
        String normalizedCategory = dto.getCategory() != null ? dto.getCategory().trim().toUpperCase() : null;

        Event event = Event.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .category(normalizedCategory)
                .venue(dto.getVenue())
                .startTime(dto.getStartTime())
                .organizer(dto.getOrganizer())
                .build();

        Event savedEvent = eventRepository.save(event);
        return convertToResponseDTO(savedEvent);
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponseDTO getEventById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sự kiện với ID: " + id));
        return convertToResponseDTO(event);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventMinifiedInfo> searchEvents(String keyword, Instant startRange, Instant endRange, Pageable pageable) {
        // Tính toán mốc thời gian an toàn: Hiện tại + 15 phút
        Instant minAllowedTime = Instant.now().plus(15, ChronoUnit.MINUTES);
        
        return eventRepository.searchEventsAdvanced(keyword, startRange, endRange, minAllowedTime, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventMinifiedInfo> getEventsByCategoryForSeo(String category, Pageable pageable) {
        String normalizedCategory = category != null ? category.trim().toUpperCase() : "";
        Instant minAllowedTime = Instant.now().plus(15, ChronoUnit.MINUTES);
        
        return eventRepository.findByCategoryForSeo(normalizedCategory, minAllowedTime, pageable);
    }

    private EventResponseDTO convertToResponseDTO(Event event) {
        return EventResponseDTO.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .category(event.getCategory())
                .venue(event.getVenue())
                .startTime(event.getStartTime())
                .organizer(event.getOrganizer())
                .build();
    }
}