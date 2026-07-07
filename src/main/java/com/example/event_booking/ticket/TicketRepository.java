package com.example.event_booking.ticket;

import com.example.event_booking.ticket.dto.TicketSummaryInfo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<TicketType, Long> {

    // Kích hoạt Pessimistic Lock phục vụ luồng giao dịch mua vé an toàn 
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TicketType t WHERE t.id = :id")
    Optional<TicketType> findByIdForUpdate(@Param("id") Long id);

    // TỐI ƯU HIỆU NĂNG: Chỉ lấy field cần thiết và lọc kho vé trống (> 0) trực tiếp từ DB
    @Query("SELECT t.id as id, t.name as name, t.price as price, " +
           "(t.totalQuantity - t.soldQuantity) as availableQuantity " +
           "FROM TicketType t " +
           "WHERE t.event.id = :eventId " +
           "AND (t.totalQuantity - t.soldQuantity) > 0")
    List<TicketSummaryInfo> findAvailableTicketsByEventId(@Param("eventId") Long eventId);
}