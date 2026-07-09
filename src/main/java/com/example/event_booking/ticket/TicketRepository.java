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

    // Kích hoạt Pessimistic Lock bảo vệ dòng dữ liệu lúc mua vé đa luồng
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TicketType t WHERE t.id = :id")
    Optional<TicketType> findByIdForUpdate(@Param("id") Long id);

    // Lấy toàn bộ hạng vé của sự kiện, tính toán trạng thái sắp cháy vé (<5%) trực tiếp từ DB
    @Query("SELECT t.id as id, t.name as name, t.price as price, t.totalQuantity as totalQuantity, t.soldQuantity as soldQuantity, " +
           "(t.totalQuantity - t.soldQuantity) as availableQuantity, " +
           "CASE WHEN (t.totalQuantity - t.soldQuantity) > 0 AND (t.totalQuantity - t.soldQuantity) * 100.0 / t.totalQuantity <= 5.0 THEN true ELSE false END as isLowStock, " +
           "t.colorHex as colorHex " +
           "FROM TicketType t " +
           "WHERE t.event.id = :eventId " +
           "ORDER BY t.price DESC")
    List<TicketSummaryInfo> findTicketsWithStockStatusByEventId(@Param("eventId") Long eventId);
}