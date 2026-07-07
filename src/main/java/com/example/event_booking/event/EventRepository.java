package com.example.event_booking.event;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.event_booking.event.dto.EventMinifiedInfo;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    @Query(
        value = "SELECT e.venue as venue, e.title as title FROM Event e WHERE " +
                "(:category IS NULL OR e.category = :category) AND " +
                "(:venue IS NULL OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :venue, '%'))) AND " +
                "(:startTime IS NULL OR e.startTime >= :startTime)",
        countQuery = "SELECT COUNT(e) FROM Event e WHERE " +
                     "(:category IS NULL OR e.category = :category) AND " +
                     "(:venue IS NULL OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :venue, '%'))) AND " +
                     "(:startTime IS NULL OR e.startTime >= :startTime)"
    )
    Page<EventMinifiedInfo> searchMinifiedEvents(
            @Param("category") String category,
            @Param("venue") String venue,
            @Param("startTime") Instant startTime,
            Pageable pageable
    );
}