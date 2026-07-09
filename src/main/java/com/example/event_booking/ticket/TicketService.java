package com.example.event_booking.ticket;

import com.example.event_booking.ticket.dto.TicketRequestDTO;
import com.example.event_booking.ticket.dto.TicketSummaryInfo;

import java.util.List;

public interface TicketService {
    void createTicketType(TicketRequestDTO dto);
    
    // Nhận toàn bộ danh sách kèm trạng thái kho số lượng
    List<TicketSummaryInfo> getTicketsByEvent(Long eventId);
    
    void reserveTickets(Long ticketTypeId, int quantity);
}