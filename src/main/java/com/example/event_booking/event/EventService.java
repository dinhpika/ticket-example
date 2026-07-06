package com.example.event_booking.event;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.event_booking.event.dto.EventRequestDTO;
import com.example.event_booking.event.dto.EventResponseDTO;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;


    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO eventRequestDTO){
        Event event = new Event();

        event.setTitle(eventRequestDTO.getTitle());
        event.setDescription(eventRequestDTO.getDescription());
        event.setCategory(eventRequestDTO.getCategory());
        event.setVenue(eventRequestDTO.getVenue());
        event.setStartTime(eventRequestDTO.getStartTime());
        event.setOrganizer(eventRequestDTO.getOrganizer());

        Event savedEvent = eventRepository.save(event);
        return mapToResponseDTO(savedEvent);
    }

    @Transactional(readOnly = true)
    public Page<EventResponseDTO> searchEvent(String keyword, String category, Pageable pageable){
        Instant now = Instant.now();
        Page<Event> page = eventRepository.searchEvent(keyword, category, now, pageable);
        return page.map(this::mapToResponseDTO);
    }

    @Transactional
    public void deleteEvent(Long id){
        if (!eventRepository.existsById(id)){
            throw new RuntimeException("Không tìm thấy sự kiện");
        }
        eventRepository.deleteById(id);
    }

    public EventResponseDTO mapToResponseDTO(Event event){
        EventResponseDTO eventDTO = new EventResponseDTO();

        eventDTO.setId(event.getId());
        eventDTO.setTitle(event.getTitle());
        eventDTO.setDescription(event.getDescription());
        eventDTO.setCategory(event.getCategory());
        eventDTO.setOrganizer(event.getOrganizer());
        eventDTO.setVenue(event.getVenue());
        eventDTO.setStartTime(event.getStartTime());

        return eventDTO;
    }
}
