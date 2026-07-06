package com.example.event_booking.booking;

import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.booking_item.BookingItem;
import com.example.event_booking.customer.Customer;
import com.example.event_booking.customer.CustomerRepository;
import com.example.event_booking.ticket.TicketType;
import com.example.event_booking.ticket.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public BookingResponseDTO createBooking(BookingRequestDTO request) {
        // 1. Kiểm tra khách hàng theo email, nếu chưa có thì tự động tạo mới
        Customer customer = customerRepository.findByEmail(request.getCustomerEmail())
                .orElseGet(() -> {
                    Customer newCustomer = new Customer();
                    newCustomer.setName(request.getCustomerName());
                    newCustomer.setEmail(request.getCustomerEmail());
                    return customerRepository.save(newCustomer);
                });

        // 2. Khởi tạo đối tượng Booking (Trạng thái PENDING)
        Booking booking = new Booking();
        booking.setReference("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setCustomer(customer);
        booking.setStatus(Status.PENDING);
        booking.setCreatedAt(Instant.now());
        booking.setItems(new ArrayList<>());

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 3. Quét qua từng item, check kho (có Lock hàng đợi) và tính tiền
        for (BookingRequestDTO.ItemRequest itemReq : request.getItems()) {
            // Hàm findById này đã được cấu hình PESSIMISTIC_WRITE ở TicketRepository để tránh overselling
            TicketType ticketType = ticketRepository.findById(itemReq.getTicketTypeId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy loại vé có ID: " + itemReq.getTicketTypeId()));

            int remainingQty = ticketType.getTotalQuantity() - ticketType.getSoldQuantity();
            if (itemReq.getQuantity() > remainingQty) {
                throw new IllegalStateException("Hết vé! '" + ticketType.getName() + "' chỉ còn lại " + remainingQty + " chỗ.");
            }

            // Trừ kho (tăng số lượng đã bán)
            ticketType.setSoldQuantity(ticketType.getSoldQuantity() + itemReq.getQuantity());
            ticketRepository.save(ticketType);

            // Tạo item chi tiết gắn vào đơn đặt vé
            BookingItem item = new BookingItem();
            item.setBooking(booking);
            item.setTicketType(ticketType);
            item.setQuantity(itemReq.getQuantity());
            item.setUnitPrice(ticketType.getPrice());
            
            booking.getItems().add(item);
            
            BigDecimal cost = ticketType.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            totalAmount = totalAmount.add(cost);
        }

        booking.setTotalAmount(totalAmount);
        Booking savedBooking = bookingRepository.save(booking);

        return mapToResponseDTO(savedBooking);
    }

    @Transactional
    public BookingResponseDTO payBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn đặt vé"));

        if (booking.getStatus() != Status.PENDING) {
            throw new IllegalStateException("Đơn hàng phải ở trạng thái PENDING mới có thể thanh toán");
        }

        // Đơn hàng đổi trạng thái sang CONFIRMED (bỏ qua cổng thanh toán thực tế)
        booking.setStatus(Status.CONFIRMED);
        return mapToResponseDTO(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponseDTO cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn đặt vé"));

        if (booking.getStatus() == Status.CANCELLED) {
            throw new IllegalStateException("Đơn hàng này đã bị hủy trước đó");
        }

        // Hoàn trả lại số lượng vé vào kho (Release Inventory)
        for (BookingItem item : booking.getItems()) {
            TicketType ticketType = ticketRepository.findById(item.getTicketType().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy loại vé để hoàn kho"));
            
            ticketType.setSoldQuantity(ticketType.getSoldQuantity() - item.getQuantity());
            ticketRepository.save(ticketType);
        }

        booking.setStatus(Status.CANCELLED);
        return mapToResponseDTO(bookingRepository.save(booking));
    }

    private BookingResponseDTO mapToResponseDTO(Booking booking) {
        BookingResponseDTO response = new BookingResponseDTO();
        response.setId(booking.getId());
        response.setReference(booking.getReference());
        response.setCustomerName(booking.getCustomer().getName());
        response.setCustomerEmail(booking.getCustomer().getEmail());
        response.setStatus(booking.getStatus());
        response.setTotalAmount(booking.getTotalAmount());
        response.setCreatedAt(booking.getCreatedAt());
        
        response.setItems(booking.getItems().stream().map(item -> {
            BookingResponseDTO.BookingItemResponse itemRes = new BookingResponseDTO.BookingItemResponse();
            itemRes.setTicketTypeId(item.getTicketType().getId());
            itemRes.setTicketTypeName(item.getTicketType().getName());
            itemRes.setQuantity(item.getQuantity());
            itemRes.setUnitPrice(item.getUnitPrice());
            return itemRes;
        }).collect(Collectors.toList()));

        return response;
    }
}