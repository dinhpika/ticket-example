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
                .soldQuantity(0) // Mặc định ban đầu chưa có vé nào được bán 
                .build();

        ticketRepository.save(ticketType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketSummaryInfo> getAvailableTicketsByEvent(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new RuntimeException("Không tìm thấy sự kiện với ID: " + eventId);
        }
        return ticketRepository.findAvailableTicketsByEventId(eventId);
    }

    @Override
    @Transactional // Duy trì @Transactional để bao bọc và giữ kết nối Pessimistic Lock an toàn 
    public void reserveTickets(Long ticketTypeId, int quantity) {
        // 1. Khóa dòng dữ liệu loại vé này lại ngay lập tức tại tầng DB 
        TicketType ticketType = ticketRepository.findByIdForUpdate(ticketTypeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy loại vé với ID: " + ticketTypeId));

        // 2. Tính toán lượng vé khả dụng
        int available = ticketType.getTotalQuantity() - ticketType.getSoldQuantity();
        if (available < quantity) {
            throw new RuntimeException("Xin lỗi, loại vé '" + ticketType.getName() + "' đã hết hoặc không đủ số lượng yêu cầu!");
        }

        // 3. Trừ kho bằng cách tăng lượng vé đã bán thực tế [cite: 55, 75]
        ticketType.setSoldQuantity(ticketType.getSoldQuantity() + quantity);
        ticketRepository.save(ticketType);
    }
}