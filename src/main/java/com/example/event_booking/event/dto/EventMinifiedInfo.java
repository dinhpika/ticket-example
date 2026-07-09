package com.example.event_booking.event.dto;

import java.time.Instant;

public interface EventMinifiedInfo {
    Long getId();
    String getTitle();
    String getCategory();
    String getVenue();
    String getOrganizer();
    Instant getStartTime();
}