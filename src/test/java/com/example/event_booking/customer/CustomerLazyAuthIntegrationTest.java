package com.example.event_booking.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.example.event_booking.EventBookingApplication;
import com.example.event_booking.booking.BookingRepository;
import com.example.event_booking.booking.BookingService;
import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.customer.dto.CustomerRequestDTO;
import com.example.event_booking.customer.dto.CustomerResponseDTO;
import com.example.event_booking.event.EventRepository;
import com.example.event_booking.event.EventService;
import com.example.event_booking.event.dto.EventRequestDTO;
import com.example.event_booking.event.dto.EventResponseDTO;
import com.example.event_booking.ticket.TicketRepository;
import com.example.event_booking.ticket.TicketService;
import com.example.event_booking.ticket.dto.TicketRequestDTO;

@SpringBootTest(classes = EventBookingApplication.class)
@ActiveProfiles("test")
class CustomerLazyAuthIntegrationTest {

    @Autowired
    private CustomerService customerService;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private BookingService bookingService;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private EventService eventService;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private TicketService ticketService;
    @Autowired
    private TicketRepository ticketRepository;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();   // 1. Xóa đơn hàng trước
        ticketRepository.deleteAll();    // 2. Xóa hạng vé
        eventRepository.deleteAll();     // 3. Xóa sự kiện
        customerRepository.deleteAll();  // 4. Xóa khách hàng sau cùng
    }

    @Test
    @DisplayName("3. Kiểm thử Đăng ký ngầm (Lazy Auth) và kiểm tra tra cứu lịch sử qua Email")
    void testLazyAuthAndHistoryRetrieval() {
        String testEmail = "congdinh@example.com";

        // 1. Nhập email bấm mua vé lần đầu -> Hệ thống tự động tạo ngầm tài khoản ẩn danh
        CustomerRequestDTO identifyReq = CustomerRequestDTO.builder().email(testEmail).build();
        CustomerResponseDTO customer = customerService.identifyOrCreateCustomer(identifyReq);
        assertNotNull(customer.getId());
        assertEquals("Khách hàng ẩn danh", customer.getName());

        // Tạo dữ liệu Event & Hạng vé mẫu để đặt đơn
        EventResponseDTO event = eventService.createEvent(EventRequestDTO.builder()
                .title("Chillies Live").category("SHOW").venue("HCM").startTime(Instant.now().plus(1, ChronoUnit.DAYS)).organizer("May").build());
        
        ticketService.createTicketType(TicketRequestDTO.builder()
                .eventId(event.getId())
                .name("Standard")
                .price(new BigDecimal("500000"))
                .totalQuantity(10)
                .build());
        Long ticketTypeId = ticketService.getTicketsByEvent(event.getId()).get(0).getId();

        // 2. Thực hiện hành động mua vé gắn với ID khách hàng vừa sinh ngầm
        BookingRequestDTO bookingReq = BookingRequestDTO.builder()
                .customerId(customer.getId())
                .items(List.of(new BookingRequestDTO.ItemRequest(ticketTypeId, 2)))
                .build();
        bookingService.createBooking(bookingReq);

        // 3. Khách dùng Email tự do tra cứu lịch sử giao dịch (Không cần ID hệ thống)
        List<BookingResponseDTO> history = customerService.getCustomerBookingHistory(testEmail);
        assertEquals(1, history.size());
        assertEquals("PENDING", history.get(0).getStatus());
        assertEquals(new BigDecimal("1000000.00"), history.get(0).getTotalAmount()); // 500k * 2 = 1M VND
    }
}