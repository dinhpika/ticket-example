package com.example.event_booking.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.example.event_booking.EventBookingApplication;
import com.example.event_booking.booking.BookingRepository;
import com.example.event_booking.event.dto.EventMinifiedInfo;
import com.example.event_booking.event.dto.EventRequestDTO;
import com.example.event_booking.event.dto.EventResponseDTO;
import com.example.event_booking.ticket.TicketRepository;
import com.example.event_booking.ticket.TicketService;
import com.example.event_booking.ticket.dto.TicketRequestDTO;
import com.example.event_booking.ticket.dto.TicketSummaryInfo;

@SpringBootTest(classes = EventBookingApplication.class)
@ActiveProfiles("test")
class EventAndTicketIntegrationTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private BookingRepository bookingRepository; 

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();  
        ticketRepository.deleteAll();   
        eventRepository.deleteAll();
    }

    @Test
    @DisplayName("1. Kiểm thử tạo Event chuẩn hóa chữ HOA Category & Tìm kiếm không dấu, lọc thời gian")
    void testCreateAndSearchEvents() {
        EventRequestDTO request = EventRequestDTO.builder()
                .title("Lễ hội âm nhạc Chillies")
                .category("music")
                .venue("Sân vận động Quân khu 7")
                .startTime(Instant.now().plus(2, ChronoUnit.DAYS))
                .organizer("Mây Lang Thang")
                .build();

        EventResponseDTO created = eventService.createEvent(request);
        assertEquals("MUSIC", created.getCategory()); 

        Page<EventMinifiedInfo> result = eventService.searchEvents("le hoi am nhac", null, null, PageRequest.of(0, 10));
        assertFalse(result.isEmpty());
        assertEquals("Lễ hội âm nhạc Chillies", result.getContent().get(0).getTitle());

        Instant startRange = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant endRange = Instant.now().plus(3, ChronoUnit.DAYS);
        Page<EventMinifiedInfo> rangeResult = eventService.searchEvents(null, startRange, endRange, PageRequest.of(0, 10));
        assertEquals(1, rangeResult.getTotalElements());
    }

    @Test
    @DisplayName("2. Kiểm thử hiển thị trạng thái sắp cháy vé (<5%) và cấu hình mã màu Hex")
    void testTicketStockStatusAndColorHex() {
        EventResponseDTO event = eventService.createEvent(EventRequestDTO.builder()
                .title("Concert Live")
                .category("SHOW")
                .venue("Hà Nội")
                .startTime(Instant.now().plus(1, ChronoUnit.DAYS))
                .organizer("VTV")
                .build());

        // ĐÃ SỬA: Nạp chuẩn xác eventId vào lòng DTO để khớp với hàm của TicketService
        TicketRequestDTO ticketReq = TicketRequestDTO.builder()
                .eventId(event.getId())
                .name("VIP")
                .price(new BigDecimal("100000"))
                .totalQuantity(100)
                .colorHex("#FF0000")
                .build();
        
        ticketService.createTicketType(ticketReq);

        List<TicketSummaryInfo> ticketsBefore = ticketService.getTicketsByEvent(event.getId());
        Long ticketId = ticketsBefore.get(0).getId();
        ticketService.reserveTickets(ticketId, 96);

        List<TicketSummaryInfo> ticketsAfter = ticketService.getTicketsByEvent(event.getId());
        TicketSummaryInfo vipTicket = ticketsAfter.get(0);

        assertEquals("#FF0000", vipTicket.getColorHex());
        assertEquals(4, vipTicket.getAvailableQuantity());
        assertTrue(vipTicket.getIsLowStock()); 
    }
}