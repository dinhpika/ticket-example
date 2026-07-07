package com.example.event_booking.booking;

import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.customer.Customer;
import com.example.event_booking.customer.CustomerRepository;
import com.example.event_booking.ticket.TicketType;
import com.example.event_booking.ticket.TicketRepository;
import com.example.event_booking.ticket.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final TicketRepository ticketRepository;
    private final TicketService ticketService; // Gọi qua Interface để tận dụng Pessimistic Lock luồng trừ kho

    @Override
    @Transactional
    public BookingResponseDTO createBooking(BookingRequestDTO dto) {
        // 1. Xác thực thông tin Khách hàng
        Customer customer = customerRepository.findById(dto.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khách hàng với ID: " + dto.getCustomerId()));

        // 2. Khởi tạo thực thể Booking tạm thời (PENDING)
        Booking booking = Booking.builder()
                .reference("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .customer(customer)
                .status(BookingStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .createdAt(Instant.now())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 3. Quét danh sách vé yêu cầu mua, kích hoạt trừ kho an toàn
        for (BookingRequestDTO.ItemRequest itemReq : dto.getItems()) {
            // Gọi qua TicketService có chứa lệnh Pessimistic Lock để bảo vệ dòng dữ liệu
            ticketService.reserveTickets(itemReq.getTicketTypeId(), itemReq.getQuantity());

            // Tìm thông tin vé (lúc này dòng vé đã được update an toàn) để tính tổng tiền đơn hàng
            TicketType ticketType = ticketRepository.findById(itemReq.getTicketTypeId()).get();
            
            BigDecimal itemTotal = ticketType.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);

            BookingItem item = BookingItem.builder()
                    .ticketType(ticketType)
                    .quantity(itemReq.getQuantity())
                    .unitPrice(ticketType.getPrice())
                    .build();
            
            booking.addItem(item);
        }

        booking.setTotalAmount(totalAmount);
        Booking savedBooking = bookingRepository.save(booking);
        return convertToResponseDTO(savedBooking);
    }

    @Override
    @Transactional
    public BookingResponseDTO simulatePayment(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng với ID: " + id));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new RuntimeException("Đơn hàng này không ở trạng thái chờ thanh toán!");
        }

        // Chuyển dịch trạng thái theo kịch bản: PENDING -> PAID -> CONFIRMED
        booking.setStatus(BookingStatus.CONFIRMED); 
        return convertToResponseDTO(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingResponseDTO cancelBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng với ID: " + id));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new RuntimeException("Đơn hàng này đã được hủy trước đó!");
        }

        // Nếu hủy đơn khi đang giữ chỗ (PENDING hoặc CONFIRMED), thực hiện trả lại số lượng vé vào kho
        if (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED) {
            for (BookingItem item : booking.getItems()) {
                TicketType ticketType = item.getTicketType();
                // Hoàn lại số lượng vé đã chiếm dụng
                ticketType.setSoldQuantity(ticketType.getSoldQuantity() - item.getQuantity());
                ticketRepository.save(ticketType);
            }
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return convertToResponseDTO(bookingRepository.save(booking));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDTO> getBookingsByCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new RuntimeException("Không tìm thấy khách hàng với ID: " + customerId);
        }
        return bookingRepository.findByCustomerId(customerId).stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    private BookingResponseDTO convertToResponseDTO(Booking booking) {
        List<BookingResponseDTO.ItemResponse> itemDTOs = booking.getItems().stream()
                .map(item -> BookingResponseDTO.ItemResponse.builder()
                        .ticketTypeId(item.getTicketType().getId())
                        .ticketTypeName(item.getTicketType().getName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .build())
                .collect(Collectors.toList());

        return BookingResponseDTO.builder()
                .id(booking.getId())
                .reference(booking.getReference())
                .customerId(booking.getCustomer().getId())
                .status(booking.getStatus().name())
                .totalAmount(booking.getTotalAmount())
                .createdAt(booking.getCreatedAt())
                .items(itemDTOs)
                .build();
    }
}