package com.example.event_booking.booking;

import com.example.event_booking.booking.dto.BookingRequestDTO;
import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.customer.Customer;
import com.example.event_booking.customer.CustomerRepository;
import com.example.event_booking.report.PdfReportService;
import com.example.event_booking.ticket.TicketType;
import com.example.event_booking.ticket.TicketRepository;
import com.example.event_booking.ticket.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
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
    private final TicketService ticketService;
    private final PdfReportService pdfReportService; // Kèm cặp với module Report mới

    @Override
    @Transactional
    public BookingResponseDTO createBooking(BookingRequestDTO dto) {
        Customer customer = customerRepository.findById(dto.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khách hàng với ID: " + dto.getCustomerId()));

        Booking booking = Booking.builder()
                .reference("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .customer(customer)
                .status(BookingStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .createdAt(Instant.now())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (BookingRequestDTO.ItemRequest itemReq : dto.getItems()) {
            ticketService.reserveTickets(itemReq.getTicketTypeId(), itemReq.getQuantity());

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

        if (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED) {
            for (BookingItem item : booking.getItems()) {
                TicketType ticketType = item.getTicketType();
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

    @Override
    @Transactional(readOnly = true)
    public ByteArrayInputStream getBookingPdfConfirmation(Long bookingId, String currency) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hóa đơn với ID: " + bookingId));
        return pdfReportService.generateBookingConfirmationPdf(convertToResponseDTO(booking), currency);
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