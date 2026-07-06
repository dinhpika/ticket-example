package com.example.event_booking.booking;

import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.customer.Customer;
import com.example.event_booking.customer.CustomerRepository;
import com.example.event_booking.event.Event;
import com.example.event_booking.event.EventRepository;
import com.example.event_booking.ticket.TicketType;
import com.example.event_booking.ticket.TicketRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class BookingFlowIntegrationTest {

    @Autowired private BookingService bookingService;
    @Autowired private EventRepository eventRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private EntityManager entityManager;

    private TicketType savedVip;
    private TicketType savedStandard;

    @BeforeEach
    @Transactional
    void setUp() {
        // Dọn sạch DB vật lý và reset ID tự tăng về 1 trước mỗi bài test
        entityManager.createNativeQuery("" +
                "TRUNCATE TABLE booking_items, bookings, ticket_types, events, customers " +
                "RESTART IDENTITY CASCADE").executeUpdate();

        // Khởi tạo 1 Event và 2 Loại vé mặc định để dùng chung cho cả 5 Test Case
        Event event = new Event();
        event.setTitle("Live Concert " + UUID.randomUUID().toString().substring(0, 5));
        event.setDescription("Đêm nhạc hội hoành tráng");
        event.setCategory("MUSIC");
        event.setVenue("Sân vận động Quân khu 7");
        event.setStartTime(Instant.parse("2026-08-15T12:00:00Z"));
        event.setOrganizer("BK Entertainment");
        Event savedEvent = eventRepository.save(event);

        TicketType vipTicket = new TicketType();
        vipTicket.setEvent(savedEvent);
        vipTicket.setName("VVIP");
        vipTicket.setPrice(new BigDecimal("2000000.00"));
        vipTicket.setTotalQuantity(50);
        vipTicket.setSoldQuantity(0);
        savedVip = ticketRepository.save(vipTicket);

        TicketType standardTicket = new TicketType();
        standardTicket.setEvent(savedEvent);
        standardTicket.setName("Standard");
        standardTicket.setPrice(new BigDecimal("600000.00"));
        standardTicket.setTotalQuantity(200);
        standardTicket.setSoldQuantity(0);
        savedStandard = ticketRepository.save(standardTicket);
    }

    // ==========================================
    // TEST 1: LUỒNG ĐẶT VÉ CHUẨN (SUCCESS)
    // ==========================================
    @Test
    @Transactional
    void test1_CreateBooking_Success() {
        BookingRequestDTO requestDTO = new BookingRequestDTO();
        requestDTO.setCustomerName("Huỳnh Công Định");
        requestDTO.setCustomerEmail("congdinh.bk@example.com");

        List<BookingRequestDTO.ItemRequest> items = new ArrayList<>();
        BookingRequestDTO.ItemRequest item1 = new BookingRequestDTO.ItemRequest();
        item1.setTicketTypeId(savedVip.getId());
        item1.setQuantity(1);
        items.add(item1);

        requestDTO.setItems(items);

        BookingResponseDTO response = bookingService.createBooking(requestDTO);

        assertNotNull(response.getId());
        assertEquals(Status.PENDING, response.getStatus()); // Mặc định tạo xong phải là PENDING[cite: 1]
        assertEquals(0, new BigDecimal("2000000.00").compareTo(response.getTotalAmount()));

        TicketType updatedVip = ticketRepository.findById(savedVip.getId()).orElseThrow();
        assertEquals(1, updatedVip.getSoldQuantity(), "Kho vé VIP phải bị trừ đi 1");
    }

    // ==========================================
    // TEST 2: KIỂM TRA CHỐNG OVERSELLING (HẾT VÉ)
    // ==========================================
    @Test
    @Transactional
    void test2_CreateBooking_FailsWhenOverselling() {
        BookingRequestDTO requestDTO = new BookingRequestDTO();
        requestDTO.setCustomerName("Khách Mua Sỉ");
        requestDTO.setCustomerEmail("sile@example.com");

        // Vé VIP chỉ có 50, cố tình mua 51 vé để test chặn lỗi
        List<BookingRequestDTO.ItemRequest> items = new ArrayList<>();
        BookingRequestDTO.ItemRequest item = new BookingRequestDTO.ItemRequest();
        item.setTicketTypeId(savedVip.getId());
        item.setQuantity(51); 
        items.add(item);
        requestDTO.setItems(items);

        // Bắt lỗi IllegalStateException từ BookingService[cite: 1]
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            bookingService.createBooking(requestDTO);
        });

        assertTrue(exception.getMessage().contains("Hết vé"));
        
        // Đảm bảo kho không bị trừ sai
        TicketType unchangedVip = ticketRepository.findById(savedVip.getId()).orElseThrow();
        assertEquals(0, unchangedVip.getSoldQuantity());
    }

    // ==========================================
    // TEST 3: TỰ ĐỘNG NHẬN DIỆN KHÁCH HÀNG CŨ (CUSTOMER REUSE)
    // ==========================================
    @Test
    @Transactional
    void test3_Customer_ReusesExistingEmail() {
        // Tạo trước 1 khách hàng vào DB
        Customer oldCustomer = new Customer();
        oldCustomer.setName("Định Cũ");
        oldCustomer.setEmail("congdinh.bk@example.com");
        customerRepository.save(oldCustomer);

        // Khách hàng đặt vé với email cũ
        BookingRequestDTO requestDTO = new BookingRequestDTO();
        requestDTO.setCustomerName("Định Mới Đổi Tên");
        requestDTO.setCustomerEmail("congdinh.bk@example.com");

        BookingRequestDTO.ItemRequest item = new BookingRequestDTO.ItemRequest();
        item.setTicketTypeId(savedStandard.getId());
        item.setQuantity(2);
        requestDTO.setItems(List.of(item));

        bookingService.createBooking(requestDTO);

        // Đảm bảo không tạo thêm khách hàng mới (Size = 1)
        List<Customer> allCustomers = customerRepository.findAll();
        assertEquals(1, allCustomers.size());
        assertEquals("congdinh.bk@example.com", allCustomers.get(0).getEmail());
    }

    // ==========================================
    // TEST 4: THANH TOÁN ĐƠN HÀNG (PENDING -> CONFIRMED)
    // ==========================================
    @Test
    @Transactional
    void test4_PayBooking_StateTransition() {
        // 1. Tạo đơn nháp trước
        BookingRequestDTO requestDTO = new BookingRequestDTO();
        requestDTO.setCustomerName("Khách Hàng A");
        requestDTO.setCustomerEmail("khacha@example.com");
        BookingRequestDTO.ItemRequest item = new BookingRequestDTO.ItemRequest();
        item.setTicketTypeId(savedStandard.getId());
        item.setQuantity(1);
        requestDTO.setItems(List.of(item));
        BookingResponseDTO initialBooking = bookingService.createBooking(requestDTO);

        // 2. Thực hiện thanh toán
        BookingResponseDTO paidBooking = bookingService.payBooking(initialBooking.getId());

        // 3. Kiểm tra trạng thái chuyển đổi thành công sang CONFIRMED[cite: 1]
        assertEquals(Status.CONFIRMED, paidBooking.getStatus());
        
        Booking dbBooking = bookingRepository.findById(initialBooking.getId()).orElseThrow();
        assertEquals(Status.CONFIRMED, dbBooking.getStatus());
    }

    // ==========================================
    // TEST 5: HỦY ĐƠN VÀ HOÀN LẠI VÉ VÀO KHO (RELEASE INVENTORY)
    // ==========================================
    @Test
    @Transactional
    void test5_CancelBooking_ReleasesInventory() {
        // 1. Tạo đơn mua 5 vé Standard
        BookingRequestDTO requestDTO = new BookingRequestDTO();
        requestDTO.setCustomerName("Khách Hàng B");
        requestDTO.setCustomerEmail("khachb@example.com");
        BookingRequestDTO.ItemRequest item = new BookingRequestDTO.ItemRequest();
        item.setTicketTypeId(savedStandard.getId());
        item.setQuantity(5);
        requestDTO.setItems(List.of(item));
        BookingResponseDTO booking = bookingService.createBooking(requestDTO);

        // Kho hiện tại đã bán 5 vé
        assertEquals(5, ticketRepository.findById(savedStandard.getId()).orElseThrow().getSoldQuantity());

        // 2. Hủy đơn hàng
        BookingResponseDTO cancelledBooking = bookingService.cancelBooking(booking.getId());

        // 3. Kiểm tra trạng thái và số lượng tồn kho được hoàn lại[cite: 1]
        assertEquals(Status.CANCELLED, cancelledBooking.getStatus());

        TicketType releasedStandard = ticketRepository.findById(savedStandard.getId()).orElseThrow();
        assertEquals(0, releasedStandard.getSoldQuantity(), "Số lượng vé phải được hoàn lại kho bằng 0");
    }
}