package com.example.event_booking.event;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {
    Page<Event> findByTitle(String title, String category, Pageable pageable);
    Page<Event> findByStartTimeBetween(Instant start, Instant end, Pageable pageable);
    @Query(value = "SELECT * FROM events e WHERE " +
           "(:keyword IS NULL OR unaccent(LOWER(e.title)) LIKE unaccent(LOWER(CONCAT('%', :keyword, '%')))) AND " +
           "(:category IS NULL OR e.category = :category) AND " +
           "(e.start_time >= :now)", 
           nativeQuery = true)
    Page<Event> searchEvent(@Param("keyword") String keyword, @Param("category") String category, @Param("now") Instant now, Pageable pageable);
}
