package com.example.event_booking.booking.dto;

import com.example.event_booking.booking.Status;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
public class BookingResponseDTO {
    private Long id;
    private String reference;
    private String customerName;
    private String customerEmail;
    private Status status;
    private BigDecimal totalAmount;
    private Instant createdAt;
    private List<BookingItemResponse> items;

    @Getter
    @Setter
    public static class BookingItemResponse {
        private Long ticketTypeId;
        private String ticketTypeName;
        private int quantity;
        private BigDecimal unitPrice;
    }
}