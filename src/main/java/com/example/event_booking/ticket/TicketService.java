package com.example.event_booking.ticket;

import com.example.event_booking.ticket.dto.TicketRequestDTO;
import com.example.event_booking.ticket.dto.TicketSummaryInfo;

import java.util.List;

public interface TicketService {
    // Luồng cấu hình vé ban đầu
    void createTicketType(TicketRequestDTO dto);
    
    // Luồng hiển thị tối ưu cho khách hàng: Chỉ xem hạng vé còn chỗ
    List<TicketSummaryInfo> getAvailableTicketsByEvent(Long eventId);
    
    // Luồng điều phối giao dịch (Sẽ được gọi bởi BookingService) [cite: 55, 62]
    void reserveTickets(Long ticketTypeId, int quantity);
}