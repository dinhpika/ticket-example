package com.example.event_booking.ticket.dto;

import java.math.BigDecimal;

public interface TicketSummaryInfo {
    Long getId();
    String getName();        
    BigDecimal getPrice();   
    int getTotalQuantity();
    int getSoldQuantity();
    int getAvailableQuantity();
    boolean getIsLowStock(); // Trả về true nếu số lượng vé còn lại <= 5% tổng số vé phát hành ban đầu
    String getColorHex();    // Mã màu sắc đại diện hạng vé truyền xuống cho FE render
}