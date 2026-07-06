package com.example.event_booking.event.dto;

import java.time.Instant;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EventResponseDTO {
    private Long id;
    private String title;
    private String description;
    private String category;
    private String venue;
    private Instant startTime;
    private String organizer;
}
