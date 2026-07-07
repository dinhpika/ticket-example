package com.example.event_booking.ticket.dto;

import java.math.BigDecimal;

public interface TicketSummaryInfo {
    Long getId();
    String getName();        // Hạng vé (Standard/VIP) 
    BigDecimal getPrice();   // Giá vé 
    int getAvailableQuantity(); // Số lượng vé còn lại tính từ DB (total - sold) 
}