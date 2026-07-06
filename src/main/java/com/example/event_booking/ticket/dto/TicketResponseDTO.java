package com.example.event_booking.ticket.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

public class TicketResponseDTO {
    private Long id;
    private String eventTitle;
    private Long eventId;
    private String name;
    private BigDecimal price;
    private Integer totalQuantity;
    private Integer soldQuantity;
}
