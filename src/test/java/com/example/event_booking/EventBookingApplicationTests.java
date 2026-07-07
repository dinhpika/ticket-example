package com.example.event_booking;

import com.example.event_booking.booking.BookingRepository;
import com.example.event_booking.booking.BookingService;
import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.customer.Customer;
import com.example.event_booking.customer.CustomerRepository;
import com.example.event_booking.event.Event;
import com.example.event_booking.event.EventRepository;
import com.example.event_booking.ticket.TicketRepository;
import com.example.event_booking.ticket.TicketType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest // Tải toàn bộ context ứng dụng để chạy Integration Test 
class EventBookingApplicationTests {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private Event savedEvent;
    private TicketType savedTicketType;
    private Customer savedCustomer;

    @BeforeEach
    void setUp() {
        // Dọn sạch data test cũ để tránh xung đột dữ liệu giữa các lượt chạy
        bookingRepository.deleteAll();
        ticketRepository.deleteAll();
        eventRepository.deleteAll();
        customerRepository.deleteAll();

        // 1. Tạo dữ liệu mẫu cho Event
        Event event = Event.builder()
                .title("Live Concert Chillies")
                .description("Đêm nhạc tôn vinh các bản hit")
                .category("MUSIC")
                .venue("Nhà thi đấu Phú Thọ")
                .startTime(Instant.now().plusSeconds(86400)) // Ngày mai (Thỏa mãn @Future)
                .organizer("Thành phố âm nhạc")
                .build();
        savedEvent = eventRepository.save(event);

        // 2. Tạo dữ liệu mẫu cho TicketType (Cấu hình ban đầu có 10 vé)
        TicketType ticketType = TicketType.builder()
                .event(savedEvent)
                .name("VIP")
                .price(new BigDecimal("1500000.00"))
                .totalQuantity(10)
                .soldQuantity(0)
                .build();
        savedTicketType = ticketRepository.save(ticketType);

        // 3. Tạo dữ liệu mẫu cho Customer
        Customer customer = Customer.builder()
                .name("Công Định")
                .email("dinh@example.com")
                .build();
        savedCustomer = customerRepository.save(customer);
    }

    // =========================================================================
    // TEST CASE 1: KIỂM THỬ LUỒNG ĐẶT VÉ THÀNH CÔNG (HAPPY PATH) [cite: 106]
    // =========================================================================
    @Test
    @DisplayName("1. Đặt vé thành công - Trừ kho chính xác và sinh mã đơn PENDING [cite: 50, 55]")
    void testCreateBooking_Success() {
        // Chuẩn bị dữ liệu yêu cầu đặt mua 2 vé VIP
        BookingRequestDTO.ItemRequest itemRequest = new BookingRequestDTO.ItemRequest(savedTicketType.getId(), 2);
        BookingRequestDTO requestDTO = BookingRequestDTO.builder()
                .customerId(savedCustomer.getId())
                .items(List.of(itemRequest))
                .build();

        // Thực thi hành động đặt vé
        BookingResponseDTO response = bookingService.createBooking(requestDTO);

        // Kiểm tra kết quả trả về (Assertions)
        assertNotNull(response);
        assertNotNull(response.getReference());
        assertEquals("PENDING", response.getStatus()); // Ban đầu phải ở trạng thái PENDING [cite: 50, 55]
        assertEquals(new BigDecimal("3000000.00"), response.getTotalAmount()); // 1.5M * 2 = 3M

        // Kiểm tra xem kho dưới DB đã cập nhật chính xác chưa
        TicketType updatedTicket = ticketRepository.findById(savedTicketType.getId()).orElseThrow();
        assertEquals(2, updatedTicket.getSoldQuantity()); // Đã bán tăng từ 0 lên 2 [cite: 75]
    }

    // =========================================================================
    // TEST CASE 2: KIỂM THỬ THẤT BẠI KHI KHO KHÔNG ĐỦ VÉ (OUT OF STOCK) [cite: 61, 62]
    // =========================================================================
    @Test
    @DisplayName("2. Đặt vé thất bại - Từ chối giao dịch và giữ nguyên kho dữ liệu nếu vượt quá số lượng")
    void testCreateBooking_OutOfStock() {
        // Kho chỉ có 10 vé, nhưng request cố tình mua hẳn 11 vé
        BookingRequestDTO.ItemRequest itemRequest = new BookingRequestDTO.ItemRequest(savedTicketType.getId(), 11);
        BookingRequestDTO requestDTO = BookingRequestDTO.builder()
                .customerId(savedCustomer.getId())
                .items(List.of(itemRequest))
                .build();

        // Kiểm tra xem hệ thống có ném ra RuntimeException như logic đã viết hay không
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(requestDTO);
        });

        assertTrue(exception.getMessage().contains("Xin lỗi, loại vé 'VIP' đã hết hoặc không đủ số lượng"));

        // Xác nhận lại kho dưới DB không hề bị thay đổi hay trừ lố
        TicketType updatedTicket = ticketRepository.findById(savedTicketType.getId()).orElseThrow();
        assertEquals(0, updatedTicket.getSoldQuantity()); // Vẫn giữ nguyên là 0 vé đã bán
    }

    // =========================================================================
    // TEST CASE 3: KIỂM THỬ QUY TRÌNH HỦY ĐƠN HOÀN VÉ VÀO KHO (LIFECYCLE) [cite: 50, 106]
    // =========================================================================
    @Test
    @DisplayName("3. Vòng đời đơn hàng - Hủy đơn hàng PENDING thành công và hoàn trả lại vé vào kho ")
    void testCancelBooking_AndReleaseInventory() {
        // Đặt mua 3 vé trước
        BookingRequestDTO.ItemRequest itemRequest = new BookingRequestDTO.ItemRequest(savedTicketType.getId(), 3);
        BookingResponseDTO booking = bookingService.createBooking(
        BookingRequestDTO.builder()
                .customerId(savedCustomer.getId())
                .items(List.of(itemRequest))
                .build()
);

        // Thực hiện lệnh hủy đơn vừa đặt
        BookingResponseDTO cancelledBooking = bookingService.cancelBooking(booking.getId());

        // Kiểm tra trạng thái đơn hàng sau hủy
        assertEquals("CANCELLED", cancelledBooking.getStatus()); // Trạng thái chuyển sang CANCELLED 

        // Kiểm tra kho xem số lượng vé chiếm dụng đã được hoàn trả (Release) lại chưa [cite: 50, 62]
        TicketType updatedTicket = ticketRepository.findById(savedTicketType.getId()).orElseThrow();
        assertEquals(0, updatedTicket.getSoldQuantity()); // Trở lại bằng 0, kho phục hồi hoàn toàn
    }

    // =========================================================================
    // TEST CASE 4: KIỂM THỬ GIẢ LẬP THANH TOÁN (PAYMENT LIFE TRANSITION) [cite: 50, 106]
    // =========================================================================
    @Test
    @DisplayName("4. Giả lập thanh toán - Đơn hàng chuyển dịch thành công sang CONFIRMED [cite: 50, 56]")
    void testSimulatePayment_Success() {
        // Đặt đơn hàng tạm
        BookingRequestDTO.ItemRequest itemRequest = new BookingRequestDTO.ItemRequest(savedTicketType.getId(), 1);
        BookingResponseDTO booking = bookingService.createBooking(
                BookingRequestDTO.builder().customerId(savedCustomer.getId()).items(List.of(itemRequest)).build()
        );

        // Kích hoạt cổng thanh toán giả lập
        BookingResponseDTO paidBooking = bookingService.simulatePayment(booking.getId());

        // Xác thực trạng thái cuối của vòng đời đặt vé [cite: 50, 56]
        assertEquals("CONFIRMED", paidBooking.getStatus());
    }

    // =========================================================================
    // TEST CASE 5: KIỂM THỬ BẤT ĐỒNG BỘ - CHỐNG BÁN LỐ VÉ (CONCURRENCY TEST) 🌟 [cite: 61, 62, 69, 106]
    // =========================================================================
    @Test
    @DisplayName("5. Đa luồng đồng thời - 15 người cùng tranh nhau mua 10 vé, đảm bảo không bao giờ bán lố [cite: 61, 62]")
    void testConcurrentBooking_PreventOverselling() throws InterruptedException {
        int numberOfThreads = 15; // 15 luồng giả lập cho 15 người dùng bấm mua cùng một tích tắc
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(1); // Đồng bộ thời điểm xuất phát cho tất cả các luồng

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Tạo sẵn 15 tài khoản khách hàng khác nhau để không bị trùng khóa ngoại dưới DB
        List<Long> customerIds = new ArrayList<>();
        for (int i = 0; i < numberOfThreads; i++) {
            Customer c = customerRepository.save(Customer.builder().name("User " + i).email("user"+i+"@test.com").build());
            customerIds.add(c.getId());
        }

        // Chuẩn bị 15 hành động đặt vé, mỗi người mua đúng 1 vé VIP
        for (int i = 0; i < numberOfThreads; i++) {
            final Long finalCustomerId = customerIds.get(i);
            executorService.execute(() -> {
                try {
                    latch.await(); // Toàn bộ luồng xếp hàng chờ ở đây
                    
                    BookingRequestDTO.ItemRequest itemRequest = new BookingRequestDTO.ItemRequest(savedTicketType.getId(), 1);
                    BookingRequestDTO requestDTO = BookingRequestDTO.builder()
                            .customerId(finalCustomerId)
                            .items(List.of(itemRequest))
                            .build();

                    bookingService.createBooking(requestDTO);
                    successCount.incrementAndGet(); // Mua thành công
                } catch (Exception e) {
                    failureCount.incrementAndGet(); // Hết vé, văng lỗi "Không đủ vé trong kho"
                }
            });
        }

        // BẬT ĐÈN XANH 🟢: Cho phép 15 luồng đồng thời lao vào tranh chấp database cùng lúc
        latch.countDown();
        executorService.shutdown();
        while (!executorService.isTerminated()) {
            Thread.sleep(50); // Chờ các luồng hoàn tất xử lý
        }

        // KIỂM TRA CHỐT CHẶN KIẾN TRÚC ĐÚNG ĐẮN:
        TicketType finalTicketState = ticketRepository.findById(savedTicketType.getId()).orElseThrow();
        
        System.out.println("====== KẾT QUẢ TEST ĐA LUỒNG ======");
        System.out.println("Số vé bán được thực tế: " + finalTicketState.getSoldQuantity());
        System.out.println("Số giao dịch đặt chỗ thành công: " + successCount.get());
        System.out.println("Số giao dịch bị chặn lại (Thất bại): " + failureCount.get());

        // Khẳng định chắc chắn: Số vé bán ra phải bằng ĐÚNG tối đa dung lượng kho (10 vé) [cite: 61, 62]
        assertEquals(10, finalTicketState.getSoldQuantity());
        assertEquals(10, successCount.get()); // Chỉ có đúng 10 người đặt thành công
        assertEquals(5, failureCount.get());  // 5 người còn lại bắt buộc phải nhận thông báo hết vé
    }
}