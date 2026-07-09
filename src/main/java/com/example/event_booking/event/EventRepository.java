package com.example.event_booking.event;

import com.example.event_booking.event.dto.EventMinifiedInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    // 1. Hàm tìm kiếm nâng cao: Tìm kiếm không dấu + Lọc khoảng thời gian + Chặn sự kiện sát giờ (< 15p)
    @Query(
        value = "SELECT e.id as id, e.title as title, e.category as category, e.venue as venue, " +
                "e.organizer as organizer, e.startTime as startTime FROM Event e WHERE " +
                "(:keyword IS NULL OR " +
                " LOWER(FUNCTION('unaccent', e.title)) LIKE LOWER(CONCAT('%', FUNCTION('unaccent', :keyword), '%')) OR " +
                " LOWER(FUNCTION('unaccent', e.organizer)) LIKE LOWER(CONCAT('%', FUNCTION('unaccent', :keyword), '%'))) AND " +
                "(CAST(:startRange AS timestamp) IS NULL OR e.startTime >= :startRange) AND " +
                "(CAST(:endRange AS timestamp) IS NULL OR e.startTime <= :endRange) AND " +
                "(e.startTime >= :minAllowedTime) " + // Điều kiện chặn cứng tối thiểu 15 phút so với hiện tại
                "ORDER BY " +
                " CASE WHEN LOWER(FUNCTION('unaccent', e.title)) LIKE LOWER(CONCAT('%', FUNCTION('unaccent', :keyword), '%')) THEN 1 ELSE 2 END ASC, " +
                " e.startTime ASC",
        countQuery = "SELECT COUNT(e) FROM Event e WHERE " +
                     "(:keyword IS NULL OR " +
                     " LOWER(FUNCTION('unaccent', e.title)) LIKE LOWER(CONCAT('%', FUNCTION('unaccent', :keyword), '%')) OR " +
                     " LOWER(FUNCTION('unaccent', e.organizer)) LIKE LOWER(CONCAT('%', FUNCTION('unaccent', :keyword), '%'))) AND " +
                     "(CAST(:startRange AS timestamp) IS NULL OR e.startTime >= :startRange) AND " +
                     "(CAST(:endRange AS timestamp) IS NULL OR e.startTime <= :endRange) AND " +
                     "(e.startTime >= :minAllowedTime)"
    )
    Page<EventMinifiedInfo> searchEventsAdvanced(
            @Param("keyword") String keyword,
            @Param("startRange") Instant startRange,
            @Param("endRange") Instant endRange,
            @Param("minAllowedTime") Instant minAllowedTime,
            Pageable pageable
    );

    // 2. Hàm phục vụ SEO: Vẫn phải tuân thủ điều kiện chặn cứng > 15 phút
    @Query(
        value = "SELECT e.id as id, e.title as title, e.category as category, e.venue as venue, " +
                "e.organizer as organizer, e.startTime as startTime FROM Event e " +
                "WHERE e.category = :category AND e.startTime >= :minAllowedTime ORDER BY e.startTime DESC",
        countQuery = "SELECT COUNT(e) FROM Event e WHERE e.category = :category AND e.startTime >= :minAllowedTime"
    )
    Page<EventMinifiedInfo> findByCategoryForSeo(
            @Param("category") String category, 
            @Param("minAllowedTime") Instant minAllowedTime, 
            Pageable pageable
    );
}