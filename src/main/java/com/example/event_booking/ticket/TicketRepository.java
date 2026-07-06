package com.example.event_booking.ticket;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

@Repository
public interface TicketRepository extends JpaRepository<TicketType, Long>{
    List<TicketType> findByEventId(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TicketType t WHERE t.id = :id")
    Optional<TicketType> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("UPDATE TicketType t SET t.soldQuantity = t.soldQuantity + :quantity " +
           "WHERE t.id = :id AND (t.soldQuantity + :quantity) <= t.totalQuantity")
    int incrementSoldQuantity(@Param("id") Long id, @Param("quantity") Integer quantity);

    @Query(value = "SELECT t.* FROM ticket_types t " +
           "INNER JOIN events e ON t.event_id = e.id " +
           "WHERE (:maxPrice IS NULL OR t.price <= :maxPrice) " +
           "AND (:keyword IS NULL OR unaccent(LOWER(e.title)) LIKE unaccent(LOWER(CONCAT('%', :keyword, '%')))) " +
           "AND (:category IS NULL OR e.category = :category) " +
           "AND (e.start_time >= :now) " +
           "AND (t.sold_quantity < t.total_quantity)",
           countQuery = "SELECT COUNT(*) FROM ticket_types t " +
                        "INNER JOIN events e ON t.event_id = e.id " +
                        "WHERE (:maxPrice IS NULL OR t.price <= :maxPrice) " +
                        "AND (:keyword IS NULL OR unaccent(LOWER(e.title)) LIKE unaccent(LOWER(CONCAT('%', :keyword, '%')))) " +
                        "AND (:category IS NULL OR e.category = :category) " +
                        "AND (e.start_time >= :now) " +
                        "AND (t.sold_quantity < t.total_quantity)",
           nativeQuery = true)
    Page<TicketType> searchAvailableTickets(
        @Param("keyword") String keyword,
        @Param("category") String category,
        @Param("maxPrice") BigDecimal maxPrice,
        @Param("now") Instant now,
        Pageable pageable
    );
}
