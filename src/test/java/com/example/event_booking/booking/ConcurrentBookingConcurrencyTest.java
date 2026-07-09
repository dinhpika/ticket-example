package com.example.event_booking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.example.event_booking.EventBookingApplication;
import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.customer.Customer;
import com.example.event_booking.customer.CustomerRepository;
import com.example.event_booking.event.Event;
import com.example.event_booking.event.EventRepository;
import com.example.event_booking.ticket.TicketRepository;
import com.example.event_booking.ticket.TicketType;

@SpringBootTest(classes = EventBookingApplication.class)
@ActiveProfiles("test")
class ConcurrentBookingConcurrencyTest {

    @Autowired
    private BookingService bookingService;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private CustomerRepository customerRepository;

    private TicketType savedTicketType;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        ticketRepository.deleteAll();
        eventRepository.deleteAll();
        customerRepository.deleteAll();

        Event event = eventRepository.save(Event.builder()
                .title("Sơn Tùng M-TP Live")
                .category("MUSIC")
                .venue("Phú Thọ")
                .startTime(Instant.now().plus(5, ChronoUnit.DAYS))
                .organizer("M-TP Ent")
                .build());

        savedTicketType = ticketRepository.save(TicketType.builder()
                .event(event)
                .name("VIP")
                .price(new BigDecimal("2000000.00"))
                .totalQuantity(10)
                .soldQuantity(0)
                .build());
    }

    @Test
    @DisplayName("4. Kiểm thử Đa luồng đồng thời - 15 người cùng giật chỗ 10 vé, Pessimistic Lock bảo vệ chặn bán lố")
    void testConcurrentBooking_Locking() throws InterruptedException {
        int numberOfThreads = 15;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> customerIds = new ArrayList<>();
        for (int i = 0; i < numberOfThreads; i++) {
            Customer c = customerRepository.save(Customer.builder().name("User " + i).email("user" + i + "@test.com").build());
            customerIds.add(c.getId());
        }

        for (int i = 0; i < numberOfThreads; i++) {
            final Long finalCustomerId = customerIds.get(i);
            executorService.execute(() -> {
                try {
                    latch.await(); 
                    bookingService.createBooking(BookingRequestDTO.builder()
                            .customerId(finalCustomerId)
                            .items(List.of(new BookingRequestDTO.ItemRequest(savedTicketType.getId(), 1)))
                            .build());
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                }
            });
        }

        latch.countDown(); 
        executorService.shutdown();
        while (!executorService.isTerminated()) {
            Thread.sleep(50);
        }

        TicketType finalTicketState = ticketRepository.findById(savedTicketType.getId()).orElseThrow();

        assertEquals(10, finalTicketState.getSoldQuantity());
        assertEquals(10, successCount.get());
        assertEquals(5, failureCount.get());
    }
}