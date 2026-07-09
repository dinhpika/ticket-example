package com.example.event_booking.ticket;

import com.example.event_booking.event.Event;
import com.example.event_booking.event.EventRepository;
import com.example.event_booking.ticket.dto.TicketRequestDTO;
import com.example.event_booking.ticket.dto.TicketSummaryInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;

    @Override
    @Transactional
    public void createTicketType(TicketRequestDTO dto) {
        Event event = eventRepository.findById(dto.getEventId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sự kiện với ID: " + dto.getEventId()));

        TicketType ticketType = TicketType.builder()
                .event(event)
                .name(dto.getName())
                .price(dto.getPrice())
                .totalQuantity(dto.getTotalQuantity())
                .soldQuantity(0)
                .colorHex(dto.getColorHex() != null ? dto.getColorHex().trim() : "#FFFFFF") // Mặc định màu trắng nếu null
                .build();

        ticketRepository.save(ticketType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketSummaryInfo> getTicketsByEvent(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new RuntimeException("Không tìm thấy sự kiện với ID: " + eventId);
        }
        return ticketRepository.findTicketsWithStockStatusByEventId(eventId);
    }

    @Override
    @Transactional
    public void reserveTickets(Long ticketTypeId, int quantity) {
        TicketType ticketType = ticketRepository.findByIdForUpdate(ticketTypeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy loại vé với ID: " + ticketTypeId));

        int available = ticketType.getTotalQuantity() - ticketType.getSoldQuantity();
        if (available < quantity) {
            throw new RuntimeException("Xin lỗi, loại vé '" + ticketType.getName() + "' đã hết hoặc không đủ số lượng yêu cầu!");
        }

        ticketType.setSoldQuantity(ticketType.getSoldQuantity() + quantity);
        ticketRepository.save(ticketType);
    }
}